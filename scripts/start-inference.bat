@echo off
cd /d %~dp0\..\inference-service

set PYTHON_CMD=python
where py >nul 2>nul && py -3.11 --version >nul 2>nul && set PYTHON_CMD=py -3.11

if not exist venv\Scripts\python.exe (
  echo Creating virtual environment using: %PYTHON_CMD%
  %PYTHON_CMD% -m venv venv
)

echo Installing dependencies...
call venv\Scripts\python.exe -m pip install -r requirements.txt

echo Starting FastAPI inference service on http://localhost:8000 ...
call venv\Scripts\python.exe -m uvicorn main:app --host 0.0.0.0 --port 8000
