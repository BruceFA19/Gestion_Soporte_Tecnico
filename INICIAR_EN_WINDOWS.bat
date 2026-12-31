@echo off
chcp 65001 >nul
setlocal
cd /d "%~dp0"
title Banco Andino - Preparacion del servidor

echo =========================================================
echo           BANCO ANDINO - SOPORTE TECNICO WEB
echo =========================================================
echo.
where javac >nul 2>&1
if errorlevel 1 (
    echo ERROR: No se encontro javac.
    echo Instala JDK 17 o superior, no solamente el JRE.
    echo Comprueba en CMD: javac -version
    pause
    exit /b 1
)

if not exist build mkdir build
if not exist data mkdir data

echo Compilando clases Java originales + adaptador web...
javac -encoding UTF-8 -d build -sourcepath src src\web\ServidorWeb.java
if errorlevel 1 (
    echo Ocurrio un error de compilacion.
    pause
    exit /b 1
)

echo.
echo Abriendo servidor Banco Andino en otra ventana...
start "Servidor Banco Andino" cmd /k "java -cp build web.ServidorWeb 8080"

echo.
echo Pagina abierta: http://localhost:8080
exit /b 0
