@echo off
title PROYOJON Launcher
echo ========================================
echo          PROYOJON WEB APPLICATION
echo ========================================
where java >nul 2>nul
if errorlevel 1 (echo Java 17 or newer is required. Install JDK 17 first. & pause & exit /b 1)
where mvn >nul 2>nul
if errorlevel 1 (echo Maven is not installed or not in PATH. Install Apache Maven 3.8+ first. & pause & exit /b 1)
echo Starting PROYOJON. First run may download dependencies...
call mvn spring-boot:run
pause
