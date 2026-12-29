@echo off
chcp 65001 >nul
cd /d %~dp0dianshang-frontend
echo ============================================
echo  启动前端  http://localhost:5173/
echo ============================================
if not exist node_modules (
  echo 首次运行，安装前端依赖...
  call npm install
)
call npm run dev
pause
