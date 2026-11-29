@echo off
echo ===================================================================
echo   Starting SwiftDispatch Auth Service (Port 8081)...
echo ===================================================================
echo.
cd auth-service
call .\mvnw.cmd spring-boot:run
pause
