@echo off
echo Checking JDK...
java -version
echo.
echo Checking Maven...
mvn -version
echo.
echo Checking Python (Python 3.11 required for inference service)...
where py >nul 2>nul && py -3.11 --version || python --version
echo.
echo Checking FFmpeg...
ffmpeg -version
echo.
echo If any of the above failed, install the missing tool and re-run this script.
pause
