@echo off
setlocal
cd /d "%~dp0"
where javac >nul 2>nul
if errorlevel 1 (
    echo ERROR: javac was not found. Install JDK 17+ and add its bin directory to PATH.
    exit /b 1
)
if not exist out mkdir out
if errorlevel 1 exit /b 1
>out\sources.txt (
    for /r src %%f in (*.java) do (
        set "pvzSourcePath=%%f"
        setlocal EnableDelayedExpansion
        echo "!pvzSourcePath:\=/!"
        endlocal
    )
)
javac -encoding UTF-8 --release 17 -Xlint:all -d out @out\sources.txt
if errorlevel 1 exit /b 1
if exist resources\graphics (
    xcopy "resources\graphics" "out\graphics\" /E /I /Y /Q >nul
    if errorlevel 1 exit /b 1
)
if exist resources\audio (
    xcopy "resources\audio" "out\audio\" /E /I /Y /Q >nul
    if errorlevel 1 exit /b 1
)
REM Audio files are PCM WAV and need no external decoder at runtime.
echo Build succeeded. Run: java -cp out pvz.Main
