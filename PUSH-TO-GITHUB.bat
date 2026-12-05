@echo off
setlocal
cd /d "%~dp0"

echo ============================================================
echo  Push LockscreenScrimFix to GitHub
echo  将 LockscreenScrimFix 推送到 GitHub
echo ============================================================
echo.
echo  Prerequisites / 前置条件:
echo    1. A GitHub account / 一个 GitHub 账号
echo    2. git installed / 已安装 git
echo    3. A personal access token (classic) with "repo" scope
echo       / 一个具备 repo 权限的个人访问令牌
echo       Create one at: https://github.com/settings/tokens
echo.
echo  Usage / 用法:
echo    PUSH-TO-GITHUB.bat YOUR_GITHUB_USERNAME REPO_NAME
echo    e.g. PUSH-TO-GITHUB.bat octocat LockscreenScrimFix
echo.

if "%~1"=="" (echo ERROR: missing GitHub username.& pause & exit /b 1)
if "%~2"=="" (echo ERROR: missing repository name.& pause & exit /b 1)

set "USER=%~1"
set "REPO=%~2"

echo.
echo  This script will use HTTPS with a Personal Access Token.
echo  When git asks for a password, paste your token (not your account password).
echo  当 git 要求输入密码时，粘贴你的令牌（不是账号密码）。
echo.

git remote remove origin 2>nul
git remote add origin "https://github.com/%USER%/%REPO%.git"
git branch -M main

echo.
echo  Pushing to https://github.com/%USER%/%REPO% ...
echo.
git push -u origin main
if errorlevel 1 (
  echo.
  echo  PUSH FAILED. Common causes / 推送失败，常见原因:
  echo    - Repository %REPO% does not exist on GitHub
  echo      (create it first at https://github.com/new, do NOT add a README)
  echo    - Wrong token or the token lacks "repo" scope
  echo    - Network / proxy issue
  echo.
  pause & exit /b 1
)

echo.
echo ============================================================
echo  SUCCESS! Repository: https://github.com/%USER%/%REPO%
echo ============================================================
pause
