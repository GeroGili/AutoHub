@echo off
title AutoHub - Servidor Backend (API Flask)
echo ===================================================
echo     Iniciando Servidor Backend de AutoHub (Flask)
echo ===================================================
cd /d "%~dp0backend"
python app.py
pause
