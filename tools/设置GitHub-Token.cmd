@echo off
REM 双击运行：打开 GitHub Token 录入窗口（无黑框）
REM 优先找带 tkinter 的 pythonw，退回 pyw，最后退回控制台版
cd /d "%~dp0"

if exist "C:\Python313\pythonw.exe" (
    start "" "C:\Python313\pythonw.exe" "%~dp0set_github_token.py"
    goto :eof
)

where pyw >nul 2>&1
if %errorlevel%==0 (
    start "" pyw "%~dp0set_github_token.py"
    goto :eof
)

where pythonw >nul 2>&1
if %errorlevel%==0 (
    start "" pythonw "%~dp0set_github_token.py"
    goto :eof
)

echo 找不到带 tkinter 的 Python。
echo 请安装 Python 后重试，或手动运行: py set_github_token.py
pause
