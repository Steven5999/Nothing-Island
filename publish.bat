@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"
title Nothing Island - publier
set V=%~1
set AUTO=
if "%V%"=="" (
  rem Pas de numero donne : on prend la version actuelle, et on avance tant qu'elle existe deja sur GitHub
  set AUTO=1
  for /f "tokens=2 delims==" %%a in ('findstr /b "versionName=" gradle.properties') do set V=%%a
)
echo.
echo  ========================================
echo   NOTHING ISLAND  -  publication v%V%
echo  ========================================
call :run
set RC=%errorlevel%
echo.
if %RC%==0 (echo  [TERMINE] Release v%V% publiee. Ouvre l'app ^> Mise a jour.) else (echo  [ERREUR] code %RC% - lis les lignes au-dessus.)
if not defined NOPAUSE pause
exit /b %RC%

:run
echo.
echo  [1/5] Outils
where git >nul 2>nul
if errorlevel 1 (echo   Git manquant : winget install Git.Git & exit /b 1)
where gh >nul 2>nul
if errorlevel 1 (echo   GitHub CLI manquant : winget install GitHub.cli ^(puis relance cmd^) & exit /b 1)
gh auth status >nul 2>nul
if errorlevel 1 (
  echo   Connexion GitHub requise, suis les instructions :
  gh auth login
  if errorlevel 1 exit /b 1
)
echo   OK

echo.
echo  [2/5] Repo
findstr /c:"TON_PSEUDO" gradle.properties >nul
if not errorlevel 1 (
  set /p REPO=  Ton repo GitHub ^(format pseudo/repo^) : 
  powershell -NoProfile -Command "(Get-Content gradle.properties) -replace '^githubRepo=.*','githubRepo=!REPO!' | Set-Content gradle.properties"
)
for /f "tokens=2 delims==" %%a in ('findstr /b "githubRepo=" gradle.properties') do set REPO=%%a
echo   %REPO%
if not exist .git (
  git init
  git branch -M main
  git remote add origin https://github.com/%REPO%.git
)

call maj.bat
if errorlevel 1 exit /b 1

:checkver
gh release view v%V% --repo %REPO% >nul 2>nul
if not errorlevel 1 (
  if defined AUTO (
    for /f %%v in ('powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0bump.ps1" -From !V!') do set V=%%v
    goto checkver
  )
  echo   La version v%V% existe deja sur GitHub. Choisis un numero plus grand.
  exit /b 1
)
echo   Version retenue : v%V%

echo.
echo  [3/5] Version
powershell -NoProfile -Command "$p='gradle.properties'; $c=Get-Content $p; $c=$c -replace '^versionName=.*','versionName=%V%'; Set-Content $p $c"
if errorlevel 1 exit /b 1
echo   v%V%

echo.
echo  [4/5] Build release
set NOPAUSE=1
set NOBUMP=1
call build.bat release
if errorlevel 1 exit /b 1

echo.
echo  Installe et teste dist\NothingIsland-v%V%.apk sur ton telephone.
set OK=
set /p OK=  Tout marche, on publie ? (o/n) : 
if /i not "!OK!"=="o" exit /b 1

echo.
echo  [5/5] Envoi sur GitHub
git add -A
git commit -m "v%V%"
git fetch origin >nul 2>nul
git pull origin main --allow-unrelated-histories --no-edit -X ours >nul 2>nul
git push -u origin main
if errorlevel 1 exit /b 1
gh release create v%V% dist\NothingIsland-v%V%.apk --title "v%V%" --generate-notes
exit /b %errorlevel%
