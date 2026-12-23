@echo off
setlocal EnableExtensions DisableDelayedExpansion
cd /d "%~dp0" || exit /b 1
echo [1/4] Checking INSWORD 1.6.0 files...
set "FILES=index.html guard.png insword-1.6.0.jar insword-resourcepack.zip SHA256SUMS.txt UPDATE.txt update.cmd"
for %%F in (%FILES%) do (
    if not exist "%%F" (
        echo Missing file: %%F
        echo Extract the complete ZIP into one folder.
        exit /b 1
    )
)
git --version || exit /b 1
set "DEST=%TEMP%\insword-%RANDOM%-%RANDOM%"
echo [2/4] Cloning Keidat/insword main to "%DEST%"
git clone --branch main --single-branch --depth 1 https://github.com/Keidat/insword.git "%DEST%"
if errorlevel 1 exit /b 1
echo [3/4] Preparing Pages files...
for %%F in (%FILES%) do (
    copy /b /y "%%F" "%DEST%\%%F" >nul
    if errorlevel 1 (
        echo Copy failed: %%F
        exit /b 1
    )
)
xcopy "versions" "%DEST%\versions" /E /I /Y >nul
if errorlevel 1 exit /b 1
cd /d "%DEST%" || exit /b 1
if not exist ".nojekyll" type nul > ".nojekyll"
git add -- .nojekyll %FILES% versions || exit /b 1
git diff --cached --quiet
if errorlevel 2 exit /b 1
if not errorlevel 1 (
    echo Already up to date.
    exit /b 0
)
git --no-pager diff --cached --stat
echo [4/4] Ready to publish
choice /c YN /n /m "Commit and push to Keidat/insword main? [Y/N] "
if not "%errorlevel%"=="1" exit /b 1
git commit -m "Add INSWORD version downloads" || exit /b 1
git push origin main || exit /b 1
echo Done. https://keidat.github.io/insword/
exit /b 0
