@echo off
cd /d %~dp0\..\backend
echo Starting Spring Boot backend on http://localhost:8080 ...
mvn spring-boot:run
