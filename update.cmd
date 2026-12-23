@echo off
setlocal
cd /d "%~dp0" || exit /b 1
set "FILES=.nojekyll index.html guard.png insword-1.3.0.jar insword-resourcepack.zip SHA256SUMS.txt UPDATE.txt update.cmd"
for %%F in (%FILES%) do if not exist "%%F" goto fail
if exist ".git" goto existing
set "DEST=%TEMP%\insword-%RANDOM%-%RANDOM%"
git clone --branch main --single-branch https://github.com/Keidat/insword.git "%DEST%" || goto fail
for %%F in (%FILES%) do copy /b /y "%%F" "%DEST%\%%F" >nul || goto fail
cd /d "%DEST%" || goto fail
:existing
git branch --show-current | findstr /x main >nul || goto fail
git remote get-url --push origin || goto fail
git fetch origin main || goto fail
git merge-base --is-ancestor FETCH_HEAD HEAD || goto fail
git diff --cached --quiet || goto fail
git status --short -- %FILES%
git log --oneline FETCH_HEAD..HEAD
choice /c YN /n /m "Commit INSWORD Pages files and push to origin/main? [Y/N] "
if not "%errorlevel%"=="1" exit /b 1
git add -- %FILES% || goto fail
git diff --cached --quiet
if errorlevel 2 goto fail
if not errorlevel 1 goto push
git commit -m "Update INSWORD Pages v1.3.0" || goto fail
:push
git push origin main || goto fail
echo Done. https://keidat.github.io/insword/
exit /b 0
:fail
echo Stopped. Check Git, origin/main and staged files. See UPDATE.txt.
exit /b 1
