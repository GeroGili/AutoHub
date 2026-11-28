@echo off
title AutoHub - Servidor Backend (API Django)
echo ===================================================
echo     Iniciando Servidor Backend de AutoHub (Django)
echo ===================================================
cd /d "%~dp0backend"
python manage.py runserver 0.0.0.0:5000
pause
