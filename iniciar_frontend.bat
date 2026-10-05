@echo off
title AutoHub - Servidor Frontend (Vite React)
echo ===================================================
echo     Iniciando Servidor Frontend de AutoHub (Vite)
echo ===================================================
cd /d "%~dp0frontend"
npm.cmd run dev
pause
