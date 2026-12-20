@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"
echo.
echo  ========================================
echo   NOTHING ISLAND  -  reparation Git
echo  ========================================
where git >nul 2>nul
if errorlevel 1 (echo   Git manquant : winget install Git.Git & exit /b 1)
if not exist .git (echo   Pas de depot Git dans ce dossier : rien a reparer. & exit /b 0)
if not exist .git\MERGE_HEAD (echo   Aucun merge en cours : rien a reparer. & exit /b 0)
echo.
echo   Merge en cours detecte, reparation...
for /f "delims=" %%f in ('git diff --name-only --diff-filter=U') do (
  set "p=%%f"
  set "p=!p:/=\!"
  findstr /b /c:"<<<<<<< " "!p!" >nul 2>nul
  if not errorlevel 1 (
    git checkout --ours -- "%%f"
    echo   Conflit regle ^(ta version est gardee^) : %%f
  )
)
git add -A
git commit -m "merge" >nul 2>nul
if exist .git\MERGE_HEAD (
  echo.
  echo   [ERREUR] Le merge n'a pas pu etre termine. Envoie-moi ce qui s'affiche ci-dessous :
  git status --short
  exit /b 1
)
echo.
echo   [OK] Git est repare. Tu peux relancer la publication.
exit /b 0
