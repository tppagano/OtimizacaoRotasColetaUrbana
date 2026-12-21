@echo off
cd /d %~dp0
if not exist out call build.bat
java -Dfile.encoding=UTF-8 -cp out rotas.app.Main %*
