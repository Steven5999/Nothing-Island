@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"
title Nothing Island - build
set MODE=%~1
if "%MODE%"=="" set MODE=debug
echo.
echo  ========================================
echo   NOTHING ISLAND  -  build %MODE%
echo  ========================================
call :run
set RC=%errorlevel%
echo.
if %RC%==0 (
  echo  [TERMINE] Tout est OK.
) else (
  echo  [ERREUR] code %RC% - lis les lignes juste au-dessus.
)
if not defined NOPAUSE pause
exit /b %RC%

:run
rem Numero de version automatique : +1 a chaque build (sauf publish.bat, qui impose le sien)
if not defined NOBUMP powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0bump.ps1" -Apply >nul
for /f "tokens=2 delims==" %%a in ('findstr /b "versionName=" gradle.properties') do set VER=%%a
echo.
echo   Version : %VER%

echo.
echo  [1/5] Java
if not defined JAVA_HOME (
  for %%P in ("%ProgramFiles%\Android\Android Studio\jbr" "%LOCALAPPDATA%\Programs\Android Studio\jbr") do (
    if exist "%%~P\bin\java.exe" set "JAVA_HOME=%%~P"
  )
)
if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"
where java >nul 2>nul
if errorlevel 1 (
  echo   Java introuvable. Installe Android Studio, ou : winget install EclipseAdoptium.Temurin.17.JDK
  exit /b 1
)
echo   OK

echo.
echo  [2/5] Repo GitHub
findstr /c:"TON_PSEUDO" gradle.properties >nul
if not errorlevel 1 (
  set /p REPO=  Ton repo GitHub ^(format pseudo/repo^) : 
  powershell -NoProfile -Command "(Get-Content gradle.properties) -replace '^githubRepo=.*','githubRepo=!REPO!' | Set-Content gradle.properties"
)
for /f "tokens=2 delims==" %%a in ('findstr /b "githubRepo=" gradle.properties') do echo   OK : %%a

echo.
echo  [3/5] SDK Android
if not exist local.properties (
  if defined ANDROID_HOME (set "SDK=%ANDROID_HOME%") else (set "SDK=%LOCALAPPDATA%\Android\Sdk")
  if not exist "!SDK!" (
    echo   SDK introuvable : !SDK!
    echo   Ouvre Android Studio une fois ^(il installe le SDK^), puis relance.
    exit /b 1
  )
  set "SDKF=!SDK:\=/!"
  echo sdk.dir=!SDKF!> local.properties
)
echo   OK

echo.
echo  [4/5] Gradle
if exist gradlew.bat goto gradle_ok
set "GR="
where gradle >nul 2>nul
if not errorlevel 1 set "GR=gradle"
if defined GR goto gradle_wrap
if not exist ".gradle-dist\gradle-8.9\bin\gradle.bat" (
  echo   Telechargement de Gradle 8.9 ^(une seule fois^)...
  if not exist .gradle-dist mkdir .gradle-dist
  curl.exe -L --progress-bar -o ".gradle-dist\g.zip" https://services.gradle.org/distributions/gradle-8.9-bin.zip
  if errorlevel 1 exit /b 1
  echo   Extraction...
  powershell -NoProfile -Command "Expand-Archive -Force '.gradle-dist\g.zip' '.gradle-dist'"
  if errorlevel 1 exit /b 1
)
set "GR=.gradle-dist\gradle-8.9\bin\gradle.bat"
:gradle_wrap
echo   Creation du wrapper...
call "%GR%" wrapper --gradle-version 8.9
if errorlevel 1 exit /b 1
:gradle_ok
echo   OK

echo.
echo  [5/5] Compilation ^(1ere fois : 5 a 15 min, Gradle telecharge tout, c'est normal^)
if /i "%MODE%"=="release" goto do_release

call gradlew.bat assembleDebug --console=plain
if errorlevel 1 exit /b 1
if not exist dist mkdir dist
copy /y app\build\outputs\apk\debug\NothingIsland-debug.apk dist\NothingIsland-debug.apk >nul
echo.
echo   APK : %CD%\dist\NothingIsland-debug.apk
if /i "%MODE%"=="install" (
  call :adb
  exit /b !errorlevel!
)
exit /b 0

:do_release
if not exist keystore.properties (
  where keytool >nul 2>nul
  if errorlevel 1 (
    echo   keytool introuvable ^(JDK manquant^).
    exit /b 1
  )
  echo   Creation de la cle de signature ^(a garder precieusement^)
  set /p PASS=  Choisis un mot de passe ^(6+ caracteres, sans espace^) : 
  keytool -genkeypair -v -keystore nothingisland.jks -alias island -keyalg RSA -keysize 2048 -validity 36500 -storepass !PASS! -keypass !PASS! -dname "CN=Nothing Island"
  if errorlevel 1 exit /b 1
  (
    echo storeFile=nothingisland.jks
    echo storePassword=!PASS!
    echo keyAlias=island
    echo keyPassword=!PASS!
  ) > keystore.properties
)
call gradlew.bat assembleRelease --console=plain
if errorlevel 1 exit /b 1
if not exist dist mkdir dist
copy /y app\build\outputs\apk\release\NothingIsland-release.apk dist\NothingIsland-v%VER%.apk >nul
echo.
echo   APK : %CD%\dist\NothingIsland-v%VER%.apk
exit /b 0

:adb
set "ADB=adb"
where adb >nul 2>nul
if errorlevel 1 set "ADB=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"
echo.
echo   Installation sur le telephone ^(USB branche + debogage USB actif^)...
"%ADB%" install -r dist\NothingIsland-debug.apk
exit /b %errorlevel%
