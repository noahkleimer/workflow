@echo off
cd /d "%~dp0"
echo Levora Backend wird gestartet ...
python server.py --port 25565 %*
if errorlevel 1 py server.py --port 25565 %*
pause
