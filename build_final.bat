cd /d D:\ConsiderMusicPlayer\demo
set JAVA_HOME=D:\JDK21
set PATH=%JAVA_HOME%\bin;%PATH%

:: 使用全新的输出目录（今天日期）
set OUTPUT_DIR=D:\ConsiderMusicPlayer_%date:~0,4%%date:~5,2%%date:~8,2%

echo 输出目录: %OUTPUT_DIR%

:: 编译
"%JAVA_HOME%\bin\javac" -encoding UTF-8 -cp "D:\javafx-sdk-21.0.11\lib\*" -d target src\main\java\com\example\ConsiderMusicPlayer.java

:: 创建 JAR
"%JAVA_HOME%\bin\jar" cvfe ConsiderMusicPlayer.jar com.example.ConsiderMusicPlayer -C target .

:: 打包 EXE
jpackage --type app-image --name ConsiderMusicPlayer --input . --main-jar ConsiderMusicPlayer.jar --main-class com.example.ConsiderMusicPlayer --module-path "D:\javafx-sdk-21.0.11\lib" --add-modules javafx.controls,javafx.media --win-console --dest "%OUTPUT_DIR%"

echo.
echo ========================================
echo 打包完成！
echo EXE 位置: %OUTPUT_DIR%\ConsiderMusicPlayer\ConsiderMusicPlayer.exe
echo ========================================
pause