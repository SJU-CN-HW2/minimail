SERVER_ENV_FILE ?= server/.env.development
CLIENT_ENV_FILE ?= client/.env.development

.PHONY: build run-server run-client

build:
	./gradlew build

run-server:
	@test -f $(SERVER_ENV_FILE) || { echo "$(SERVER_ENV_FILE) 파일이 없습니다. server/.env.example을 복사해 만드세요."; exit 1; }
	set -a; . $(SERVER_ENV_FILE); set +a; ./gradlew :server:run --console=plain

# run-client: 터미널 IUTF8이 꺼져 있으면 백스페이스가 한글을 1바이트만 지워 깨진 문자가 전송된다.
# 설정은 이 터미널 세션에 남지만 UTF-8 터미널에 맞는 값이다. 터미널이 없으면 조용히 넘어간다.
run-client:
	@test -f $(CLIENT_ENV_FILE) || { echo "$(CLIENT_ENV_FILE) 파일이 없습니다. client/.env.example을 복사해 만드세요."; exit 1; }
	@stty iutf8 2>/dev/null || true
	set -a; . $(CLIENT_ENV_FILE); set +a; ./gradlew :client:run --console=plain
