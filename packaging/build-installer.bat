@echo off
rem Збирає інсталятор TextEdit-1.0.0.exe.
rem Потрібно: JDK 21 (jpackage), Maven і WiX Toolset 3.x у PATH (https://wixtoolset.org).
rem Запускати з кореня проєкту.
chcp 65001 >nul
setlocal

set VERSION=1.0.0

call mvn -q -B package -DskipTests || exit /b 1

if exist target\jpackage-input rmdir /s /q target\jpackage-input
mkdir target\jpackage-input
copy /y target\TextEdit.jar target\jpackage-input\ >nul

if not exist dist mkdir dist

jpackage --type exe ^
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
  --win-menu ^
  --win-menu-group "TextEdit" ^
  --win-shortcut ^
  --win-dir-chooser ^
  --win-per-user-install ^
  --win-upgrade-uuid 6f1c9a52-3d0e-4c8b-9a77-2e5b1d4c8f10 ^
  --dest dist || exit /b 1

echo.
echo Готово: dist\TextEdit-%VERSION%.exe
