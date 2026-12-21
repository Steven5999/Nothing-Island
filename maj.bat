@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"
echo.
echo  Recuperation de la derniere version de developpement
set DEV=%TEMP%\ni-dev
if exist "!DEV!" rmdir /s /q "!DEV!"
call gh repo clone Steven5999/nothing-island-dev "!DEV!" -- --depth 1
if errorlevel 1 exit /b 1
if not exist "!DEV!\app\src\main\AndroidManifest.xml" (
  echo   Le depot de dev ne contient pas app\src\main. Arret.
  exit /b 1
)
rem Sauvegarde du code actuel avant de le remplacer (s'il n'y en a pas encore, rien a sauvegarder)
if exist "app\src" (
  robocopy "app\src" "%USERPROFILE%\ni-sauvegarde\src" /MIR >nul
  if errorlevel 8 exit /b 1
)
robocopy "!DEV!" "." /E /XD .git .gradle .kotlin build dist /XF *.jks keystore.properties local.properties gradle.properties publish.bat menu.bat maj.bat .gitignore >nul
if errorlevel 8 exit /b 1
echo   OK

exit /b 0
