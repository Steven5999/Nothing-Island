@echo off
cd /d "%~dp0"
set NOPAUSE=1
title Nothing Island
color 0F
:menu
cls
echo.
echo   NOTHING ISLAND
echo   ------------------------------------------
echo    [1] Build debug (cree l'APK)
echo    [2] Build + installer sur le telephone (USB)
echo    [3] Build release signe
echo    [4] Publier une mise a jour sur GitHub
echo    [5] Reparer Git (merge bloque / conflits)
echo    [Q] Quitter
echo   ------------------------------------------
set C=
set /p C=  Choix : 
if /i "%C%"=="1" call build.bat debug
if /i "%C%"=="2" call build.bat install
if /i "%C%"=="3" call build.bat release
if /i "%C%"=="4" goto publier
if /i "%C%"=="5" call repair.bat
if /i "%C%"=="Q" exit /b
echo.
pause
goto menu

:publier
set V=
set /p V=  Numero de version (Entree = automatique) : 
call publish.bat %V%
echo.
pause
goto menu
