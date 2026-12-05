package com.example.lockscreenscrimfix;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * LockscreenScrimFix v3.3 — 精简版（行为与 v3.2 完全一致）
 *
 * 作用：去掉正常亮屏锁屏壁纸的压暗，包括上滑解锁瞬间的暗色闪烁；
 *       保留锁屏下拉通知栏 / QS 展开时的背景压暗。
 *
 * 唯一收口点
 * ----------
 * ScrimView.setViewAlpha(float) 是 ScrimView.mViewAlpha 的运行时唯一写入者，
 * 而 mViewAlpha 直接驱动 mDrawable.setAlpha((int)(alpha*255))。
 * 所有写入方最终都汇聚到这里：
 *   1. ScrimController.setScrimAlpha -> updateScrimColor
 *   2. ScrimController 内部 ValueAnimator 的 onAnimationUpdate -> updateScrimColor
 *   3. ScrimController$$ExternalSyntheticLambda3（Compose KeyguardTransition 订阅）
 *      -> 直接 setViewAlpha（绕过 1，上滑闪烁的来源）
 *   4. ScrimState.prepare（AOD / blanking）
 * 所以只 hook 这一个方法即可，v3.2 里的 setScrimAlpha 钩子是冗余的，已移除。
 *
 * 性能
 * ----
 * - 反射 Field 在加载时解析一次并缓存，热路径无 getDeclaredField / setAccessible。
 * - mScrimBehind 缓存为对象引用，热路径第一道判断只是引用比较。
 * - 数值读取用 getFloat / getBoolean，不做装箱。
 * - 状态判断用 Enum.name() + 字符串常量 equals，无字符串拼接、无对象分配。
 * - 无逐次日志，仅保留一行启动自检。
 */
public class Entry implements IXposedHookLoadPackage {

    private static final String TAG = "LockscreenScrimFix";

    private static final String CLS_CONTROLLER = "com.android.systemui.statusbar.phone.ScrimController";
    private static final String CLS_SCRIM_VIEW = "com.android.systemui.scrim.ScrimView";

    /** PIN / 图案界面是否保留压暗。 */
    private static final boolean KEEP_BOUNCER_DIM = false;

    // ---- 缓存的反射句柄（加载时解析一次）----
    private static Field F_SCRIM_NAME;      // ScrimView.mScrimName
    private static Field F_STATE;           // ScrimController.mState
    private static Field F_BEHIND;          // ScrimController.mScrimBehind
    private static Field F_KSC;             // ScrimController.mKeyguardStateController
    private static Field F_SHADE_PROGRESS;  // ScrimController.mTransitionToFullShadeProgress
    private static Field F_QS_EXP;          // ScrimController.mQsExpansion

    private static Field F_SHOWING;         // KeyguardStateControllerImpl.mShowing
    private static Field F_GOING_AWAY;      // ...mKeyguardGoingAway
    private static Field F_FADING_AWAY;     // ...mKeyguardFadingAway
    private static Field F_DISMISS_TOUCH;   // ...mDismissingFromTouch
    private static Field F_FLING_DISMISS;   // ...mFlingingToDismissKeyguard

    // ---- 运行时状态 ----
    private static volatile Object sController;
    private static volatile Object sBehind;

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp) {
        if (!"com.android.systemui".equals(lp.packageName)) return;
        try {
            Class<?> controller = XposedHelpers.findClass(CLS_CONTROLLER, lp.classLoader);
            Class<?> scrimView = XposedHelpers.findClass(CLS_SCRIM_VIEW, lp.classLoader);

            F_SCRIM_NAME = resolve(scrimView, "mScrimName");
            F_STATE = resolve(controller, "mState");
            F_BEHIND = resolve(controller, "mScrimBehind");
            F_KSC = resolve(controller, "mKeyguardStateController");
            F_SHADE_PROGRESS = resolve(controller, "mTransitionToFullShadeProgress");
            F_QS_EXP = resolve(controller, "mQsExpansion");

            hookCapture(controller);
            boolean hooked = hookSetViewAlpha(scrimView);

            XposedBridge.log(TAG + ": v3.3 loaded | setViewAlpha=" + (hooked ? "ok" : "MISSING")
                    + " mState=" + (F_STATE != null ? "ok" : "MISSING")
                    + " mScrimBehind=" + (F_BEHIND != null ? "ok" : "MISSING")
                    + " mKeyguardStateController=" + (F_KSC != null ? "ok" : "MISSING"));
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": init error " + t);
        }
    }

    // ---------------------------------------------------------------- hooks

    /**
     * 主修复。热路径：引用比较 -> 取值 -> 判断 -> 归零。
     */
    private boolean hookSetViewAlpha(Class<?> scrimView) {
        Method target = null;
        try {
            target = scrimView.getDeclaredMethod("setViewAlpha", float.class);
        } catch (Throwable ignored) {
            // 名字被改过的 ROM：退化为"单个 float 参数的 viewalpha setter"
            for (Method m : scrimView.getDeclaredMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (p.length == 1 && p[0] == float.class
                        && m.getName().toLowerCase().contains("viewalpha")) {
                    target = m;
                    break;
                }
            }
        }
        if (target == null) return false;

        target.setAccessible(true);
        XposedBridge.hookMethod(target, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                try {
                    Object view = param.thisObject;
                    Object behind = sBehind;

                    // 第一道：绝大多数调用（front / notifications scrim）在这里直接返回
                    if (view != behind) {
                        if (behind != null) return;
                        if (!isBehindByName(view)) return;  // 控制器尚未装配完成时的兜底
                    }

                    Object arg = param.args[0];
                    if (!(arg instanceof Float)) return;
                    if ((Float) arg <= 0f) return;

                    if (!suppress()) return;
                    param.args[0] = 0f;
                } catch (Throwable ignored) {
                    // 任何异常都不影响 SystemUI 本身的行为
                }
            }
        });
        return true;
    }

    /** 捕获 ScrimController 实例并解析其依赖字段，全部就绪后才标记完成。 */
    private void hookCapture(Class<?> controller) {
        // 优先挂 updateScrims；老/新 ROM 若改名则退回 applyAndDispatchState
        Method target = null;
        for (Method m : controller.getDeclaredMethods()) {
            if ("updateScrims".equals(m.getName())) { target = m; break; }
            if ("applyAndDispatchState".equals(m.getName())) target = m;
        }
        if (target == null) return;

        target.setAccessible(true);
        XposedBridge.hookMethod(target, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (sBehind != null) return;   // 已捕获，后续调用只做一次空判断
                capture(param.thisObject);
            }
        });
    }

    private static void capture(Object controller) {
        Object behind = obj(F_BEHIND, controller);
        Object ksc = obj(F_KSC, controller);
        if (behind == null || ksc == null) return;  // 还没装配好，下次再试

        if (F_SHOWING == null) {
            Class<?> kc = ksc.getClass();
            F_SHOWING = resolve(kc, "mShowing");
            F_GOING_AWAY = resolve(kc, "mKeyguardGoingAway");
            F_FADING_AWAY = resolve(kc, "mKeyguardFadingAway");
            F_DISMISS_TOUCH = resolve(kc, "mDismissingFromTouch");
            F_FLING_DISMISS = resolve(kc, "mFlingingToDismissKeyguard");
        }

        // 先发布 controller，再发布 behind：这样即使两个 volatile 写入之间被读到，
        // 也只会落到"按名字兜底"的路径，不会出现空窗。
        sController = controller;
        sBehind = behind;
    }

    // ------------------------------------------------------------- decisions

    /** 是否抑制本次 alpha 写入。 */
    private static boolean suppress() {
        Object c = sController;
        if (c == null) return false;

        Object st = obj(F_STATE, c);
        if (!(st instanceof Enum)) return false;
        String s = ((Enum<?>) st).name();

        // 息屏类状态一律不碰
        if ("AOD".equals(s) || "PULSING".equals(s) || "DREAMING".equals(s)
                || "OFF".equals(s) || "BRIGHTNESS_MIRROR".equals(s)
                || "GLANCEABLE_HUB".equals(s) || "GLANCEABLE_HUB_OVER_DREAM".equals(s)) {
            return false;
        }

        Object ksc = obj(F_KSC, c);
        if (!bool(F_SHOWING, ksc)) return false;

        // 锁屏通知栏已展开：压暗是通知可读性设计，必须保留
        if ("SHADE_LOCKED".equals(s)) return false;
        // 正在下拉通知栏 / QS 已展开：保留
        if (flt(F_SHADE_PROGRESS, c) > 0.001f) return false;
        if (flt(F_QS_EXP, c) > 0.001f) return false;

        // 普通锁屏稳态
        if ("KEYGUARD".equals(s)) return true;
        // PIN / 图案界面
        if (s.contains("BOUNCER")) return !KEEP_BOUNCER_DIM;
        // 解锁过渡：状态可能已切成 UNLOCKED，但 Lambda3 仍会写回 0.2
        return bool(F_GOING_AWAY, ksc) || bool(F_FADING_AWAY, ksc)
                || bool(F_DISMISS_TOUCH, ksc) || bool(F_FLING_DISMISS, ksc);
    }

    private static boolean isBehindByName(Object view) {
        Field f = F_SCRIM_NAME;
        if (f == null) return false;
        Object n = obj(f, view);
        if (!(n instanceof String)) return false;
        String s = (String) n;
        return "behind_scrim".equals(s) || s.contains("behind");
    }

    // --------------------------------------------------------------- 反射工具

    private static Field resolve(Class<?> cls, String name) {
        Class<?> c = cls;
        while (c != null) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException e) {
                c = c.getSuperclass();
            } catch (Throwable t) {
                return null;
            }
        }
        return null;
    }

    private static Object obj(Field f, Object o) {
        if (f == null || o == null) return null;
        try {
            return f.get(o);
        } catch (Throwable t) {
            return null;
        }
    }

    private static float flt(Field f, Object o) {
        if (f == null || o == null) return 0f;
        try {
            return f.getFloat(o);
        } catch (Throwable t) {
            return 0f;
        }
    }

    private static boolean bool(Field f, Object o) {
        if (f == null || o == null) return false;
        try {
            return f.getBoolean(o);
        } catch (Throwable t) {
            return false;
        }
    }
}
