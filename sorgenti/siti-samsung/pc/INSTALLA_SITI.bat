@echo off
setlocal
title Installo Siti sulla TV Samsung
cd /d "%~dp0"
set LOG=esito-siti.txt
echo Installazione %date% %time% > %LOG%
del tv.txt 2>nul
echo.
echo  Accendi la TV Samsung. La aspetto fino a 15 minuti e poi installo da solo.
set TV=
set N=0
:cerca
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0trova-tv.ps1" >> %LOG% 2>&1
if exist tv.txt set /p TV=<tv.txt
if defined TV goto trovata
set /a N+=1
echo tentativo %N% %time%: TV non trovata >> %LOG%
echo  Tentativo %N%: TV non ancora trovata...
if %N% GEQ 120 goto errore
timeout /t 3 /nobreak >nul
goto cerca
:trovata
echo  TV: %TV%
echo TV: %TV% >> %LOG%
set T=%TV%:26101
sdb.exe kill-server >nul 2>&1
sdb.exe connect %T% >> %LOG% 2>&1
timeout /t 3 /nobreak >nul
sdb.exe devices >> %LOG% 2>&1
sdb.exe -s %T% capability >> %LOG% 2>&1
echo  Metto Siti. TV Italia e Telecamere restano come sono. Non spegnere la TV...
call :prova siti.wgt
if not errorlevel 1 goto fatto
timeout /t 5 /nobreak >nul
sdb.exe -s %T% shell 0 vd_appuninstall SitiCasa01 >> %LOG% 2>&1
timeout /t 3 /nobreak >nul
call :prova siti.wgt
if not errorlevel 1 goto fatto
goto errore
:prova
set F=/opt/usr/apps/tmp/siti%random%.wgt
echo --- %1 >> %LOG%
sdb.exe -s %T% push %1 %F% >> %LOG% 2>&1
sdb.exe -s %T% shell 0 vd_appinstall SitiCasa01 %F% > prova.txt 2>&1
type prova.txt >> %LOG%
findstr /i /c:"install completed" prova.txt >nul
exit /b %errorlevel%
:fatto
echo.
echo  FATTO: Siti e' sulla TV. La apro.
echo RISULTATO: OK >> %LOG%
sdb.exe -s %T% shell 0 was_execute SitiCasa01.Siti >> %LOG% 2>&1
goto fine
:errore
echo.
echo  NON RIUSCITO. Torna nella chat: leggo io il file esito-siti.txt.
echo RISULTATO: ERRORE >> %LOG%
ipconfig | findstr IPv4 >> %LOG%
:fine
sdb.exe kill-server >nul 2>&1
del prova.txt tv.txt 2>nul
echo.
pause
