@echo off
echo ===================================================================
echo   SwiftDispatch Logistics - Full Microservices Launcher
echo ===================================================================
echo.
echo [1/6] Starting Eureka Discovery Server on Port 8761...
start "Eureka Server [8761]" cmd /k "cd eureka-server && mvnw.cmd spring-boot:run"
echo Waiting 12 seconds for Eureka Server to initialize...
timeout /t 12 /nobreak >nul

echo [2/6] Starting Auth Service on Port 8081...
start "Auth Service [8081]" cmd /k "cd auth-service && mvnw.cmd spring-boot:run"
echo Waiting 8 seconds...
timeout /t 8 /nobreak >nul

echo [3/6] Starting Notification Service on Port 8084...
start "Notification Service [8084]" cmd /k "cd notification-service && mvnw.cmd spring-boot:run"
echo Waiting 6 seconds...
timeout /t 6 /nobreak >nul

echo [4/6] Starting Tracking Service on Port 8083...
start "Tracking Service [8083]" cmd /k "cd tracking-service && mvnw.cmd spring-boot:run"
echo Waiting 6 seconds...
timeout /t 6 /nobreak >nul

echo [5/6] Starting Shipment Service on Port 8082...
start "Shipment Service [8082]" cmd /k "cd shipment-service && mvnw.cmd spring-boot:run"
echo Waiting 6 seconds...
timeout /t 6 /nobreak >nul

echo [6/6] Starting API Gateway on Port 8080...
start "API Gateway [8080]" cmd /k "cd api-gateway && mvnw.cmd spring-boot:run"

echo.
echo ===================================================================
echo   All 6 Backend Services Launched!
echo   - Eureka Dashboard:     http://localhost:8761
echo   - API Gateway:          http://localhost:8080
echo   - Auth Service:         http://localhost:8081
echo   - Shipment Service:     http://localhost:8082
echo   - Tracking Service:     http://localhost:8083
echo   - Notification Service: http://localhost:8084
echo.
echo   Start Frontend with: cd frontend ^&^& npm run dev
echo   Frontend URL: http://localhost:5173
echo ===================================================================
pause
