@echo off
title AutoHub - Lanzador Integral
echo ========================================================
echo        AutoHub: Plataforma Integral de Mantenimiento
echo                y Asistencia Vehicular
echo ========================================================
echo [1/3] Iniciando Backend en puerto 5000...
start "AutoHub Backend" cmd /k "cd /d ""%~dp0backend"" && python manage.py runserver 0.0.0.0:5000"

echo [2/3] Esperando 2 segundos para inicializar base de datos...
timeout /t 2 /nobreak > nul

echo [3/3] Iniciando Frontend en puerto 5173...
start "AutoHub Frontend" cmd /k "cd /d ""%~dp0frontend"" && npm.cmd run dev"

timeout /t 2 /nobreak > nul
echo Abriendo la aplicacion en http://localhost:5173 ...
start http://localhost:5173

echo ========================================================
echo   Plataforma lista. Para detenerla cierre las ventanas.
echo ========================================================
