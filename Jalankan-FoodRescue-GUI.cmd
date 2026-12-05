@echo off
setlocal
cd /d "%~dp0"
where javac >nul 2>&1
if errorlevel 1 (
    echo JDK 17 atau lebih baru harus tersedia di PATH.
    pause
    exit /b 1
)
if not exist "lib\sqlite-jdbc-*.jar" (
    echo File sqlite-jdbc-*.jar belum ada di folder lib\
    pause
    exit /b 1
)
if not exist "out" mkdir "out"
javac --release 17 -encoding UTF-8 -sourcepath src -d out src\com\unsil\foodrescue\DesktopMain.java
if errorlevel 1 (
    pause
    exit /b 1
)
start "" javaw -cp "out;lib/*" com.unsil.foodrescue.DesktopMain

