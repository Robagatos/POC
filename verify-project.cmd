@echo off
setlocal EnableExtensions EnableDelayedExpansion

set "ROOT_DIR=%~dp0"
cd /d "%ROOT_DIR%"

set "MODE=%~1"
if "%MODE%"=="" set "MODE=all"

if /I "%MODE%"=="help" goto :help
if /I "%MODE%"=="all" goto :all
if /I "%MODE%"=="build" goto :build
if /I "%MODE%"=="test" goto :test
if /I "%MODE%"=="api" goto :api

echo [ERROR] Invalid mode: %MODE%
goto :help

:all
call :run_build || goto :fail
call :run_test || goto :fail
call :run_api || goto :fail
goto :ok

:build
call :run_build || goto :fail
goto :ok

:test
call :run_test || goto :fail
goto :ok

:api
call :run_api || goto :fail
goto :ok

:run_build
echo.
echo === Build: mvn clean compile ===
call mvn -ntp clean compile
if errorlevel 1 (
  echo [ERROR] Build failed.
  exit /b 1
)
exit /b 0

:run_test
echo.
echo === Tests: mvn test ===
call mvn -ntp test
if errorlevel 1 (
  echo [ERROR] Tests failed.
  exit /b 1
)
exit /b 0

:run_api
echo.
echo === API smoke tests ===
echo [INFO] Assumes app is running on http://localhost:8080

a) health check
call :check_status "http://localhost:8080/actuator/health" 200 || exit /b 1

rem Positive cases from statement
call :check_price "2020-06-14T10:00:00" 1 || exit /b 1
call :check_price "2020-06-14T16:00:00" 2 || exit /b 1
call :check_price "2020-06-14T21:00:00" 1 || exit /b 1
call :check_price "2020-06-15T10:00:00" 3 || exit /b 1
call :check_price "2020-06-16T21:00:00" 4 || exit /b 1

rem Negative case (no applicable price)
call :check_status "http://localhost:8080/api/prices?date=2019-06-14T10:00:00^&productId=35455^&brandId=1" 404 || exit /b 1

echo [OK] API smoke tests passed.
exit /b 0

:check_price
set "DATE=%~1"
set "EXPECTED=%~2"
set "URL=http://localhost:8080/api/prices?date=%DATE%^&productId=35455^&brandId=1"

for /f %%i in ('powershell -NoProfile -Command "try { (Invoke-WebRequest -Uri '%URL%' -UseBasicParsing -TimeoutSec 10).StatusCode } catch { if ($_.Exception.Response) { [int]$_.Exception.Response.StatusCode } else { 0 } }"') do set "STATUS=%%i"
if not "%STATUS%"=="200" (
  echo [ERROR] %DATE% expected HTTP 200, got %STATUS%.
  exit /b 1
)

for /f %%i in ('powershell -NoProfile -Command "try { $r = Invoke-RestMethod -Uri '%URL%' -TimeoutSec 10; [int]$r.priceList } catch { -1 }"') do set "PRICELIST=%%i"
if not "%PRICELIST%"=="%EXPECTED%" (
  echo [ERROR] %DATE% expected priceList %EXPECTED%, got %PRICELIST%.
  exit /b 1
)

echo [OK] %DATE% -> priceList %PRICELIST%
exit /b 0

:check_status
set "URL=%~1"
set "EXPECTED_STATUS=%~2"
for /f %%i in ('powershell -NoProfile -Command "try { (Invoke-WebRequest -Uri '%URL%' -UseBasicParsing -TimeoutSec 10).StatusCode } catch { if ($_.Exception.Response) { [int]$_.Exception.Response.StatusCode } else { 0 } }"') do set "STATUS=%%i"
if not "%STATUS%"=="%EXPECTED_STATUS%" (
  echo [ERROR] %URL% expected HTTP %EXPECTED_STATUS%, got %STATUS%.
  exit /b 1
)
echo [OK] %URL% -> HTTP %STATUS%
exit /b 0

:ok
echo.
echo [OK] verify-project.cmd finished successfully.
exit /b 0

:fail
echo.
echo [FAIL] verify-project.cmd finished with errors.
exit /b 1

:help
echo Usage: verify-project.cmd [all^|build^|test^|api^|help]
echo   all   - build + test + api smoke tests
echo   build - build only
echo   test  - tests only
echo   api   - API smoke tests only (app must be running)
exit /b 1
