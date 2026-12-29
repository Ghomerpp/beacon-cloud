@echo off
chcp 65001 >nul
cd /d %~dp0
echo ============================================
echo  启动后端（首次会先 Maven 打包）
echo  端口: 8081   需本机 MySQL 已启动(dianshang 库)
echo ============================================
call mvn -q -DskipTests package
if errorlevel 1 (
  echo 打包失败，请检查 Maven / JDK 17
  pause
  exit /b 1
)
"%JAVA_HOME%\bin\java.exe" -jar dianshang-web\target\dianshang-web-1.0.0-SNAPSHOT.jar
pause
