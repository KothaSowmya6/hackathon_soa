@echo off
echo ===================================================================
echo   Starting SwiftDispatch API Gateway (Port 8080)...
echo ===================================================================
echo.
cd api-gateway
call .\mvnw.cmd spring-boot:run
pause
