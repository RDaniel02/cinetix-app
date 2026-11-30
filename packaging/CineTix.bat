@echo off
setlocal
cd /d "%~dp0"
set "JAVA=java.exe"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "JAVA=%JAVA_HOME%\bin\java.exe"
if exist "%~dp0runtime\bin\java.exe" set "JAVA=%~dp0runtime\bin\java.exe"
"%JAVA%" --enable-native-access=ALL-UNNAMED -ea -jar "%~dp0CineTix.jar"
set "RC=%ERRORLEVEL%"
if not "%RC%"=="0" (
    echo.
    echo CineTix gagal dijalankan. Pastikan Java 17+ x64 tersedia dan semua JAR lengkap.
    pause
)
exit /b %RC%
