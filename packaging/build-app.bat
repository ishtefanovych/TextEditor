@echo off
rem Збирає папку з TextEdit.exe і вбудованою Java та пакує її в zip.
rem Потрібно: JDK 21 (jpackage) і Maven у PATH. Запускати з кореня проєкту.
chcp 65001 >nul
setlocal

set VERSION=1.0.0

call mvn -q -B package -DskipTests || exit /b 1

if exist target\jpackage-input rmdir /s /q target\jpackage-input
mkdir target\jpackage-input
copy /y target\TextEdit.jar target\jpackage-input\ >nul

if exist dist rmdir /s /q dist

jpackage --type app-image ^
  --name TextEdit ^
  --app-version %VERSION% ^
  --vendor "KPI" ^
  --description "Текстовий редактор" ^
  --input target\jpackage-input ^
  --main-jar TextEdit.jar ^
  --main-class ua.kpi.textedit.app.Main ^
  --icon packaging\textedit.ico ^
  --add-modules java.base,java.desktop,java.sql,java.logging,jdk.charsets ^
  --jlink-options "--strip-debug --no-header-files --no-man-pages" ^
  --java-options "-Dfile.encoding=UTF-8" ^
  --java-options "--enable-native-access=ALL-UNNAMED" ^
  --dest dist || exit /b 1

powershell -NoProfile -Command "Compress-Archive -Path dist\TextEdit -DestinationPath dist\TextEdit-%VERSION%-windows.zip -Force" || exit /b 1

echo.
echo Готово: dist\TextEdit\TextEdit.exe
echo Архів для користувача: dist\TextEdit-%VERSION%-windows.zip
