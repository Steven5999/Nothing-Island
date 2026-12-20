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
echo    [Q] Quitter
echo   ------------------------------------------
set C=
set /p C=  Choix : 
if /i "%C%"=="1" call build.bat debug
if /i "%C%"=="2" call build.bat install
if /i "%C%"=="3" call build.bat release
<<<<<<< HEAD
if /i "%C%"=="4" goto publier
=======
if /i "%C%"=="4" (
  set V=
  set /p V=  Numero de version, ex 1.1.0 : 
  call publish.bat %V%
)
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
if /i "%C%"=="Q" exit /b
echo.
pause
goto menu
<<<<<<< HEAD

:publier
set V=
set /p V=  Numero de version, ex 1.1.0 : 
call publish.bat %V%
echo.
pause
goto menu
=======
>>>>>>> 218ea3fc45ef99422193a4e7db8f1192fa7bb121
