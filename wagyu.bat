@echo off
title Wagyu Suite - Web Security Testing Toolkit
color 0A

echo ============================================
echo    WAGYU SUITE - Web Security Toolkit
echo ============================================
echo.

set SCRIPT_DIR=%~dp0

:menu
echo [1] Compilar o projeto
echo [2] Abrir UI Desktop (padrao)
echo [3] Rodar API Server (porta 8090)
echo [4] Rodar testes
echo [0] Sair
echo.
set /p choice="Escolha [2]: "

if "%choice%"=="" set choice=2
if "%choice%"=="1" goto compile
if "%choice%"=="2" goto ui
if "%choice%"=="3" goto api
if "%choice%"=="4" goto test
if "%choice%"=="0" goto exit

echo Opcao invalida!
pause
goto menu

:compile
echo.
echo [INFO] Compilando projeto...
cd /d "%SCRIPT_DIR%"
call mvn clean install -DskipTests
if %errorlevel% neq 0 (
    echo [ERRO] Falha na compilacao!
    pause
    goto menu
)
echo [OK] Projeto compilado com sucesso!
pause
goto menu

:ui
echo.
echo [INFO] Iniciando Wagyu Suite UI...
cd /d "%SCRIPT_DIR%"

REM Detectar JavaFX
set JAVAFX_MODS=
if exist "%SCRIPT_DIR%javafx-sdk-21.0.2\lib" (
    set JAVAFX_MODS=%SCRIPT_DIR%javafx-sdk-21.0.2\lib
)

REM Montar classpath
set CP=wagyu-ui\target\classes
for %%j in (wagyu-ui\target\lib\*.jar) do set CP=!CP!;%%j
for %%j in (wagyu-core\target\classes) do set CP=!CP!;%%j
for %%j in (wagyu-proxy\target\classes) do set CP=!CP!;%%j
for %%j in (wagyu-repeater\target\classes) do set CP=!CP!;%%j
for %%j in (wagyu-intruder\target\classes) do set CP=!CP!;%%j
for %%j in (wagyu-scanner\target\classes) do set CP=!CP!;%%j
for %%j in (wagyu-collaborator\target\classes) do set CP=!CP!;%%j

REM Tentar rodar via spring-boot first
call mvn spring-boot:run -pl wagyu-ui -q 2>nul
if %errorlevel% neq 0 (
    echo [INFO] Tentando via classpath direto...
    java --module-path "%JAVAFX_MODS%" -cp "%CP%" com.wagyu.ui.WagyuUIApplication
)
pause
goto menu

:api
echo.
echo [INFO] Iniciando Wagyu API Server na porta 8090...
cd /d "%SCRIPT_DIR%wagyu-api"
call mvn spring-boot:run
pause
goto menu

:test
echo.
echo [INFO] Rodando testes...
cd /d "%SCRIPT_DIR%"
call mvn test
pause
goto menu

:exit
exit
