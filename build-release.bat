@echo off
setlocal enabledelayedexpansion

echo ========================================
echo       WeTyper 打包脚本 (Windows)
echo ========================================
echo.

:: 检查是否在项目根目录
if not exist "build.gradle" (
    echo [ERROR] 请在WeTyper项目根目录下运行此脚本
    pause
    exit /b 1
)

if not exist "settings.gradle" (
    echo [ERROR] 请在WeTyper项目根目录下运行此脚本
    pause
    exit /b 1
)

echo [INFO] 开始打包...

:: 清理构建
echo [INFO] 清理之前的构建...
call gradlew clean
if errorlevel 1 (
    echo [ERROR] 清理失败
    pause
    exit /b 1
)
echo [SUCCESS] 构建清理完成

:: 构建Release版本
echo [INFO] 构建Release版本...
call gradlew assembleRelease
if errorlevel 1 (
    echo [ERROR] 构建失败
    pause
    exit /b 1
)
echo [SUCCESS] Release版本构建完成

:: 检查APK文件
set unsigned_apk=app\build\outputs\apk\release\app-release-unsigned.apk
if not exist "%unsigned_apk%" (
    echo [ERROR] 未找到未签名的APK文件: %unsigned_apk%
    pause
    exit /b 1
)

:: 复制到release目录
echo [INFO] 复制APK到release目录...
copy "%unsigned_apk%" "release\wetyper-release-unsigned.apk" >nul
if errorlevel 1 (
    echo [ERROR] 复制失败
    pause
    exit /b 1
)
echo [SUCCESS] 未签名APK已复制到: release\wetyper-release-unsigned.apk

echo.
echo [SUCCESS] 打包完成！
echo [INFO] 如需签名，请使用apksigner工具进行签名
echo.
pause