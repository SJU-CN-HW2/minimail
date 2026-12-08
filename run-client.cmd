@echo off
chcp 65001 > nul
rem Windows용 클라이언트 실행 스크립트. Makefile의 run-client와 같은 일을 한다.
rem 맨 위 chcp 65001은 콘솔을 UTF-8로 바꾼다. 한글 주석보다 먼저 와야 하며, 없으면 한국어 Windows 콘솔(CP949)에서 한글 입출력이 깨진다.
setlocal
cd /d "%~dp0"
if not exist "client\.env.development" (
  echo client\.env.development 파일이 없습니다. client\.env.example을 복사해 만드세요.
  exit /b 1
)
rem env 파일의 KEY=value 줄을 환경변수로 읽고(주석·빈 줄 제외, 작은따옴표 제거) Gradle로 실행한다.
powershell -NoProfile -ExecutionPolicy Bypass -Command "Get-Content -LiteralPath 'client\.env.development' -Encoding UTF8 | Where-Object { $_ -match '^\s*[^#\s][^=]*=' } | ForEach-Object { $pair = $_ -split '=', 2; $value = $pair[1].Trim(); if ($value -match '^''(.*)''$') { $value = $Matches[1] }; [Environment]::SetEnvironmentVariable($pair[0].Trim(), $value) }; & '.\gradlew.bat' ':client:run' '--console=plain'; exit $LASTEXITCODE"
exit /b %ERRORLEVEL%
