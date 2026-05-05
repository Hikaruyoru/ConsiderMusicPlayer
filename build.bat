@echo off
chcp 65001 >nul
setlocal enabledelayedexpansion

REM ========== 配置区域 ==========
set JAVA_HOME=D:\JDK21
set JAVAFX_PATH=D:\javafx-sdk-21.0.11
set PROJECT_NAME=ConsiderMusicPlayer
set MAIN_CLASS=com.example.ConsiderMusicPlayer
set ICON_PATH=src\main\resources\icon.ico
REM =============================

set PATH=%JAVA_HOME%\bin;%PATH%

echo ========================================
echo   Consider Music Player 打包工具
echo ========================================
echo.

REM 清理
echo [1/6] 清理旧文件...
if exist target rmdir /s /q target
if exist %PROJECT_NAME%.jar del %PROJECT_NAME%.jar

REM 创建输出目录（放在项目外面，避免递归）
set OUTPUT_DIR=D:\ConsiderMusicPlayerInstaller
if exist "%OUTPUT_DIR%" rmdir /s /q "%OUTPUT_DIR%"
mkdir "%OUTPUT_DIR%" 2>nul
mkdir target 2>nul

REM 编译
echo [2/6] 编译 Java 文件...
"%JAVA_HOME%\bin\javac" -encoding UTF-8 -cp "%JAVAFX_PATH%\lib\*" -d target src\main\java\com\example\ConsiderMusicPlayer.java
if errorlevel 1 (
    echo 编译失败！
    pause
    exit /b 1
)

REM 创建 JAR
echo [3/6] 创建 JAR 文件...
echo Main-Class: %MAIN_CLASS% > manifest.txt
"%JAVA_HOME%\bin\jar" cvfm %PROJECT_NAME%.jar manifest.txt -C target .
del manifest.txt

REM 检查图标文件
set ICON_ARG=
if exist "%ICON_PATH%" (
    echo 找到图标文件: %ICON_PATH%
    set ICON_ARG=--icon "%ICON_PATH%"
) else (
    echo 警告: 未找到图标文件
)

REM 打包 EXE
echo [4/6] 打包为 EXE...
jpackage --type app-image --name "%PROJECT_NAME%" --input . --main-jar %PROJECT_NAME%.jar --main-class %MAIN_CLASS% --module-path "%JAVAFX_PATH%\lib" --add-modules javafx.controls,javafx.media --win-console --vendor "Consider" --copyright "Copyright 2024 Consider. Licensed under MIT" --description "Consider Music Player - 高质量音乐播放器" --dest "%OUTPUT_DIR%" %ICON_ARG%

if errorlevel 1 (
    echo jpackage 失败
    pause
    exit /b 1
)

REM 复制默认背景
echo [5/6] 复制资源文件...
if exist bg.jpg copy bg.jpg "%OUTPUT_DIR%\%PROJECT_NAME%\" 2>nul
if exist bg.png copy bg.png "%OUTPUT_DIR%\%PROJECT_NAME%\" 2>nul

REM 创建启动脚本
echo [6/6] 创建启动脚本...
echo @echo off > "%OUTPUT_DIR%\%PROJECT_NAME%\启动音乐播放器.bat"
echo start "" "%PROJECT_NAME%.exe" >> "%OUTPUT_DIR%\%PROJECT_NAME%\启动音乐播放器.bat"

echo.
echo ========================================
echo   打包完成！
echo ========================================
echo.
echo EXE 位置: %OUTPUT_DIR%\%PROJECT_NAME%\%PROJECT_NAME%.exe
echo.
echo 发布时请打包整个文件夹: %OUTPUT_DIR%\%PROJECT_NAME%
echo.
pause