@echo off
setlocal
cd /d "%~dp0" || exit /b 1
if not exist ".git" goto fail
git branch --show-current | findstr /x main >nul || goto fail
git remote get-url --push origin || goto fail
git fetch origin main || goto fail
git merge-base --is-ancestor FETCH_HEAD HEAD || goto fail
git status --short --untracked-files=all || goto fail
git log --oneline FETCH_HEAD..HEAD || goto fail
choice /c YN /n /m "Commit Pages files and staged changes and push to origin/main? [Y/N] "
if not "%errorlevel%"=="1" exit /b 1
git add -- .nojekyll index.html guard.png insword-1.2.1.jar insword-resourcepack.zip SHA256SUMS.txt UPDATE.txt update.cmd || goto fail
git diff --cached --quiet
if errorlevel 2 goto fail
if errorlevel 1 git commit -m "Update INSWORD" || goto fail
git push origin main || goto fail
echo Done.
exit /b 0
:fail
echo Stopped. Check the repository, main branch, and remote changes. See UPDATE.txt.
exit /b 1
