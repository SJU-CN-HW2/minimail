# minimail

<!-- AUTO-VERSION-SECTION: DO NOT EDIT MANUALLY -->
## 최신 버전 : v0.10.0 (2026-12-08)

> TCP 소켓 위에서 **SMTP · POP3 · IMAP**을 직접 구현한 교육용 경량 메일 시스템

minimail은 메일 서버와 클라이언트를 **외부 네트워크 프레임워크 없이 순수 Java 21 소켓 API**만으로 만든 프로젝트입니다. 메일을 보내는 SMTP, 내려받는 POP3, 서버에서 관리하는 IMAP 세 프로토콜을 각각 별도 포트에서 처리하고, 메일 데이터는 PostgreSQL에 저장합니다. 세 프로토콜이 같은 메일함을 공유하므로 SMTP로 보낸 메일을 POP3와 IMAP으로 읽을 수 있습니다.

## 목차

- [주요 기능](#주요-기능)
- [아키텍처](#아키텍처)
- [지원 명령](#지원-명령)
- [네트워크 구현](#네트워크-구현)
- [빠른 시작](#빠른-시작)
- [사용법](#사용법)
- [원격 서버에 접속하기](#원격-서버에-접속하기)
- [설정](#설정)
- [프로젝트 구조](#프로젝트-구조)
- [배포](#배포)
- [제한 사항](#제한-사항)
- [팀](#팀)
- [문서](#문서)
- [라이선스](#라이선스)

## 주요 기능

- **세 프로토콜 서버**: SMTP(메일 전송), POP3(메일 내려받기), IMAP(서버에서 메일함 관리)를 각자의 포트에서 동시에 제공합니다.
- **프로토콜 상태 머신**: 각 프로토콜의 상태 전이(예: IMAP `NOT AUTHENTICATED → AUTHENTICATED → SELECTED`)와 오류 응답(`NO`/`BAD`, `-ERR`, `5xx`)을 구현했습니다.
- **연결마다 가상 스레드**: 블로킹 소켓 입출력과 가상 스레드로 연결을 처리하고, 동시 연결 수와 읽기 제한 시간을 제한합니다.
- **PostgreSQL 저장**: 순수 JDBC와 HikariCP, Flyway 마이그레이션으로 회원·메일함·메일을 저장합니다.
- **Java 클라이언트**: 보낸 줄(`C:`)과 받은 줄(`S:`) 원문을 그대로 화면에 보여 주는 콘솔 클라이언트, 구현한 모든 명령을 한 단계씩 보여 주는 **전체 시연** 모드, 계정을 골라 로그인한 뒤 명령을 치지 않고 메뉴로 메일을 보내고·읽고·지우는 **내 메일함**이 있습니다.

## 아키텍처

```text
 ┌──────────────┐   SMTP  :20025   ┌──────────────────────────┐        ┌────────────┐
 │  Java        │ ───────────────▶ │                          │  JDBC  │            │
 │  클라이언트    │   POP3  :20110   │  minimail 서버 (Java 21)  │ ─────▶ │ PostgreSQL │
 │  (콘솔)       │ ───────────────▶ │  연결마다 가상 스레드        │        │  + Flyway  │
 │              │   IMAP  :20143   │                          │        │            │
 └──────────────┘ ───────────────▶ └──────────────────────────┘        └────────────┘
```

| 구성 요소 | 설명 |
|---|---|
| `server` | 세 프로토콜의 리스너와 세션 처리, 저장 계층. 시작할 때 DB 마이그레이션을 적용하고 시연용 계정을 넣습니다. |
| `client` | SMTP·POP3·IMAP 콘솔 클라이언트. 서버 내부 코드와 DB에 의존하지 않고 소켓으로만 통신합니다. |
| PostgreSQL | 회원, 메일함(INBOX · Sent · Trash), 메일, 플래그를 저장합니다. 서버만 접근합니다. |

기본 포트는 SMTP `20025`, POP3 `20110`, IMAP `20143`이며 환경변수로 바꿀 수 있습니다.

## 지원 명령

| 프로토콜 | 명령 | 개수 |
|---|---|---|
| SMTP | `HELO` `EHLO` `MAIL` `RCPT` `DATA` `RSET` `NOOP` `QUIT` | 8 |
| POP3 | `USER` `PASS` `STAT` `LIST` `RETR` `DELE` `RSET` `UIDL` `NOOP` `QUIT` | 10 |
| IMAP | `CAPABILITY` `NOOP` `LOGOUT` `LOGIN` `LIST` `SELECT` `EXAMINE` `STATUS` `FETCH` `STORE` `EXPUNGE` `CLOSE` `COPY` `UID` `APPEND` | 15 |

IMAP은 RFC 3501(IMAP4rev1)을 기준으로 한 부분 구현입니다. 지원 범위와 RFC와 다른 점은 [README_IMAP.md](README_IMAP.md)에 정리했습니다.

## 네트워크 구현

### TCP 소켓과 동시 연결 처리

`TcpServer`는 `ServerSocket`으로 지정된 포트에서 연결을 수락합니다. 프로토콜별 플랫폼 스레드가 `accept()` 루프를 실행하고, 수락된 연결은 Java 21 Virtual Thread에서 블로킹 방식으로 처리합니다.

```mermaid
flowchart TD
    A[ServerSocket.accept] --> B{Semaphore 획득 성공?}
    B -->|아니오| C[소켓 종료]
    B -->|예| D[Virtual Thread 생성]
    D --> E[Session 및 ProtocolHandler 생성]
    E --> F[onConnect / Greeting]
    F --> G[Session.readLine]
    G --> H{입력 수신 및 연결 유지?}
    H -->|예| I[Handler.onLine / 응답 전송]
    I --> G
    H -->|종료 또는 오류| J[onDisconnect / 소켓 종료]
    J --> K[Semaphore 반환]
```

| 구성 요소 | 책임 |
| --- | --- |
| `TcpServer` | 리스너 시작, 연결 수락, Virtual Thread 생성, 연결 제한 및 정리 |
| `Session` | Socket 입출력 스트림, 줄 단위 메시지 처리, 읽기 타임아웃, 소켓 종료 |
| `ProtocolHandler` | 연결 시작·명령 수신·연결 종료에 대한 공통 인터페이스 |
| 프로토콜별 Handler | 명령 해석, 세션 상태 검증, 비즈니스 처리, 프로토콜 응답 생성 |

동시 연결 제한은 서버 전체가 아니라 **리스너별 최대 100개**입니다. 연결 종료 또는 오류 발생 시 소켓을 정리하고 획득한 Semaphore permit을 반환합니다.

### TCP 스트림과 메시지 프레이밍

TCP는 바이트 스트림을 제공하며 애플리케이션 메시지의 경계를 보장하지 않습니다. minimail은 `Session`에서 입력 스트림을 읽어 LF(`\n`)를 기준으로 한 줄을 구성하고, CRLF(`\r\n`) 입력의 CR을 제거합니다. 출력 시에는 명령과 응답 뒤에 CRLF를 붙이고 UTF-8 바이트로 전송합니다.

- 한 번의 TCP 수신이 곧 하나의 프로토콜 명령이라고 가정하지 않습니다.
- SMTP DATA 종료 및 POP3 다중 행 응답은 `.`으로 구성된 종료 줄을 사용합니다.
- 본문에 포함된 `.`의 모호성을 해소하기 위해 dot-stuffing을 처리합니다.
- IMAP은 명령 태그와 동일한 태그의 완료 응답을 통해 명령 처리 결과를 구분합니다.

### 프로토콜 상태 및 오류 처리

| 프로토콜 | 주요 세션 상태 | 응답 방식 |
| --- | --- | --- |
| SMTP | `CONNECTED` → `GREETED` → `MAIL_FROM` → `RCPT_TO` → `DATA` | `220`, `250`, `354`, `4xx`, `5xx` 등 |
| POP3 | `AUTHORIZATION` → `TRANSACTION` (`QUIT` 때 삭제 표시를 반영) | `+OK`, `-ERR` |
| IMAP | `NOT_AUTHENTICATED` → `AUTHENTICATED` → `SELECTED` → `LOGOUT` | 태그가 붙은 `OK`, `NO`, `BAD`, 비태그 응답 |

각 연결에 독립적인 세션 상태를 유지하여 인증 이전의 메일 조회, 수신자 지정 이전의 SMTP DATA 등 허용되지 않는 명령 순서를 처리합니다. 정상 종료뿐 아니라 소켓 오류, 읽기 타임아웃 및 연결 종료에 대한 정리 로직을 공통 TCP 계층에 둡니다.

### 연결 및 자원 제한

| 항목 | 설정값 |
| --- | ---: |
| SMTP 읽기 타임아웃 (`SO_TIMEOUT`) | 5분 |
| POP3 읽기 타임아웃 (`SO_TIMEOUT`) | 10분 |
| IMAP 읽기 타임아웃 (`SO_TIMEOUT`) | 30분 |
| 최대 동시 연결 | 리스너별 100개 |
| 줄 길이 제한 기준 (`MAXIMUM_LINE_BYTES`) | 65,536바이트 |
| SMTP 메시지 크기 제한 기준 | 10 MiB |
| DB 커넥션 풀 최대 크기 | 10개 |
| DB 커넥션 획득 제한 시간 | 5초 |

읽기 타임아웃은 소켓의 블로킹 읽기에 적용됩니다. 줄 길이는 공통 상수 기준이며, 실제 `Session`의 길이 검사는 줄 종료 문자 길이에 해당하는 여유를 포함합니다.

## 빠른 시작

### 요구 환경

| 항목 | 용도 |
|---|---|
| JDK 21 | 서버와 클라이언트 빌드·실행 |
| `make` | 빌드·실행 명령(macOS·Linux). Windows는 필요 없음 |
| Docker | PostgreSQL 실행 |
| 인터넷 연결 | 첫 빌드에서 Gradle 배포본과 의존성을 내려받음 |

Gradle은 저장소에 포함된 래퍼(`./gradlew`)를 쓰므로 따로 설치하지 않아도 됩니다.

> **Windows**: `make` 대신 저장소에 포함된 `gradlew.bat`, `run-server.cmd`, `run-client.cmd`를 씁니다. 아래 각 단계의 Windows 명령은 PowerShell 기준이며 저장소 루트에서 실행합니다.

### 1. 저장소 받기

```bash
git clone https://github.com/SJU-CN-HW2/minimail.git
cd minimail
```

### 2. PostgreSQL 실행

서버는 시작할 때 PostgreSQL에 연결하고 테이블을 만듭니다(Flyway). 아래 값으로 DB를 준비합니다.

| 항목 | 값 |
|---|---|
| 사용자 | `minimail` |
| 데이터베이스 | `minimail` |
| 포트 | `5432` |
| 비밀번호 | 직접 정함(3단계의 `DB_PASSWORD`와 같아야 함) |

**방법 A. [infra-automation](https://github.com/Chuseok22/infra-automation) 사용** (Docker, Docker Compose, Node.js 18.18 이상 필요)

```bash
npx @chuseok22/infra-automation docker-db
```

설치할 DB에서 `postgres`를 고르고, 질문에 위 표의 값(사용자 `minimail`, DB `minimail`, 포트 `5432`, 직접 정한 비밀번호)을 입력합니다. 컨테이너 이름은 기본값(`postgres`)을 쓰고, 같은 이름의 컨테이너가 이미 있으면 다른 이름을 입력합니다. 도구가 `~/ContainerData` 아래에 `docker-compose.yml`을 만들고, 마지막에 컨테이너를 바로 실행할지 묻습니다(기본값 `Y`). 이 도구는 pgvector와 PostGIS가 든 PostgreSQL 이미지를 직접 빌드하므로 첫 실행에 시간이 걸릴 수 있습니다(minimail은 확장 기능을 쓰지 않습니다).

**방법 B. Docker 한 줄** (Node.js 불필요)

```bash
docker run -d --name minimail-postgres \
  -e POSTGRES_USER=minimail \
  -e POSTGRES_PASSWORD=<비밀번호> \
  -e POSTGRES_DB=minimail \
  -p 5432:5432 \
  postgres:17
```

Windows PowerShell에서는 `\` 줄 이어 쓰기가 되지 않으므로 한 줄로 입력합니다.

```powershell
docker run -d --name minimail-postgres -e POSTGRES_USER=minimail -e POSTGRES_PASSWORD=<비밀번호> -e POSTGRES_DB=minimail -p 5432:5432 postgres:17
```

### 3. 환경 파일 만들기

서버와 클라이언트는 환경변수 파일을 읽습니다. 예시 파일을 복사해 만듭니다.

```bash
cp server/.env.example server/.env.development
cp client/.env.example client/.env.development
```

Windows:

```powershell
copy server\.env.example server\.env.development
copy client\.env.example client\.env.development
```

`server/.env.development`에서 `DB_PASSWORD`를 2단계에서 정한 비밀번호로 바꿉니다. 나머지 값(`DB_HOST=localhost`, 포트 등)은 기본값 그대로 쓰면 됩니다. 값의 의미는 [설정](#설정)을 참고하세요.

> 이미 `5432` 포트를 쓰는 PostgreSQL이 있다면 2단계에서 다른 포트(예: `15432`)로 DB를 띄우고(방법 B는 `-p 15432:5432`), `server/.env.development`의 `DB_PORT`를 같은 값으로 바꿉니다.

### 4. 빌드

```bash
make build
```

Windows:

```powershell
.\gradlew.bat build
```

### 5. 서버 실행

```bash
make run-server
```

Windows:

```powershell
.\run-server.cmd
```

로그에 세 프로토콜의 `리스너 시작`이 나오면 준비된 것입니다. 서버는 시작할 때 테이블을 만들고 시연용 계정과 메일함(INBOX · Sent · Trash)을 넣습니다. 종료는 `Ctrl-C`입니다.

### 6. 클라이언트 실행

서버를 켜 둔 채 **새 터미널**에서 실행합니다.

```bash
make run-client
```

Windows:

```powershell
.\run-client.cmd
```

`run-client.cmd`는 한글 입출력이 깨지지 않도록 실행 전에 콘솔을 UTF-8(`chcp 65001`)로 바꿉니다.

## 사용법

클라이언트를 실행하면 메뉴가 나옵니다.

```text
1. 메일 보내기 (SMTP)
2. 메일 받기 (POP3)
3. 메일함 열기 (IMAP)
4. 전체 시연 (SMTP → POP3 → IMAP)
5. 내 메일함
0. 종료
선택:
```

### 시연용 계정

서버가 시작할 때 아래 계정을 만듭니다. 비밀번호는 아이디(`@` 앞)와 같습니다. 시연용 계정이므로 실제 서비스에 쓰지 마세요.

| 주소 | 비밀번호 |
|---|---|
| `koeun@minimail.test` | `koeun` |
| `jihoon@minimail.test` | `jihoon` |
| `sungjo@minimail.test` | `sungjo` |

### 1. 메일 보내기 (SMTP)

보내는 사람, 받는 사람(여러 명은 **쉼표**로 구분), 제목, 본문을 차례로 입력합니다. 본문은 `.`만 있는 줄로 끝납니다. 보낸 줄(`C:`)과 서버 응답(`S:`)이 그대로 표시됩니다.

### 2. 메일 받기 (POP3)

주소와 비밀번호로 로그인한 뒤 메뉴에서 목록(`LIST`), 읽기(`RETR`), 삭제 표시(`DELE`), 표시 취소(`RSET`)를 고릅니다. 삭제 표시한 메일은 종료(`QUIT`)할 때 실제로 지워집니다.

### 3. 메일함 열기 (IMAP)

IMAP 서버에 접속해 **명령을 직접 입력**합니다. 태그(`a1`, `a2`, …)는 자동으로 붙습니다. 끝내려면 `LOGOUT`을 입력합니다. 읽을 메일이 없으면 먼저 1번 메뉴로 메일을 보내세요.

```text
LOGIN jihoon@minimail.test jihoon
SELECT INBOX
FETCH 1 (FLAGS UID RFC822.SIZE)
FETCH 1 BODY[]
LOGOUT
```

### 4. 전체 시연

서버가 구현한 **명령을 하나씩 순서대로** 보여 줍니다. SMTP 14단계, POP3 13단계, IMAP 19단계로 모두 46단계이며, 각 프로토콜의 오류 응답과 상태 전이도 포함합니다. 시연은 sungjo가 koeun과 jihoon에게 메일을 보내고, koeun이 POP3로, jihoon이 IMAP으로 읽는 흐름입니다.

단계마다 제목과 설명이 나오고 키 입력을 기다립니다.

| 입력 | 동작 |
|---|---|
| `Enter` | 이 단계를 실행하고 다음 단계로 이동 |
| `i` | 지금 연결에서 **직접 입력**(빈 줄이나 `done`으로 돌아옴) |
| `q` | 시연을 끝내고 메뉴로 돌아감 |

시연은 번호를 응답에서 읽어 쓰기 때문에 이전 실행이 남긴 메일이 있어도 다시 실행할 수 있습니다. 실행할 때마다 koeun의 메일 한 통과 jihoon의 INBOX 메일 한 통을 지우고, jihoon의 Trash에 사본이 쌓입니다.

### 5. 내 메일함

여러 사람이 각자 노트북에서 같은 서버에 접속해 **자기 계정의 메일 클라이언트처럼** 쓰는 메뉴입니다. 명령을 치지 않고 번호만 고르며, 주고받은 줄(`C:`/`S:`)은 그대로 보입니다.

1. 계정을 번호로 고르면 IMAP으로 접속해 로그인합니다. 이 IMAP 연결은 로그아웃할 때까지 유지됩니다.
2. 메뉴에서 동작을 고릅니다.

```text
[SMTP] 1 메일 쓰기
[POP3] 2 받은편지함
[IMAP] 3 메일함 목록·상태   4 메일함 열기   5 새 메일 확인
99 직접 입력(IMAP)   0 로그아웃
```

| 메뉴 | 동작 |
|---|---|
| 1 메일 쓰기 | 받는 사람을 번호로 고르고(여러 명은 `1,3`) 제목·본문을 입력합니다(Enter면 기본 문구). SMTP로 보낸 뒤 사본을 IMAP `APPEND`로 Sent에 넣습니다 |
| 2 받은편지함 | POP3로 접속해 `STAT`·`LIST`를 보이고, 메일을 고르면 읽기(`RETR`)·삭제(`DELE`)를 할 수 있습니다. 나갈 때 `QUIT`으로 삭제가 반영됩니다 |
| 3 메일함 목록·상태 | `LIST`와 메일함마다 `STATUS`(메일 수, 안 읽은 수) |
| 4 메일함 열기 | 메일함을 고르면 `SELECT` 후 보낸 사람·제목·날짜 목록(`FETCH ... BODY.PEEK[HEADER.FIELDS ...]`)을 보입니다. 메일을 고르면 읽기(`BODY[]`, 읽음 표시가 켜짐), 읽음 표시(`STORE`), 휴지통으로 이동(`COPY` → `STORE \Deleted` → `EXPUNGE`), 삭제를 할 수 있습니다 |
| 5 새 메일 확인 | `NOOP`. 메일함을 연 뒤 다른 사람이 보낸 메일이 있으면 `* n EXISTS`로 알립니다 |
| 99 직접 입력 | 열린 IMAP 연결에 명령을 직접 보냅니다(빈 줄이면 돌아옴) |

IMAP의 삭제·이동은 `EXPUNGE`를 쓰므로 그 메일함에 이미 `\Deleted` 표시된 다른 메일도 함께 지워집니다.

### 네트워크 관찰하기

주고받는 내용을 눈으로 확인하려면 서버 로그와 패킷 캡처를 클라이언트 옆에 띄우세요.

- 서버를 실행한 터미널에는 연결마다 `C:`(받은 줄)와 `S:`(보낸 줄)가 기록됩니다.
- Wireshark나 `tcpdump`로 TCP `20025`, `20110`, `20143`을 캡처하면 평문 프로토콜이 그대로 오가는 모습을 볼 수 있습니다. 같은 컴퓨터에서 실행할 때는 루프백 인터페이스를 선택하고 표시 필터는 `tcp.port in {20025 20110 20143}`를 씁니다.

### `nc`로 직접 접속하기

클라이언트 없이도 평문 프로토콜이므로 `nc`로 서버와 직접 대화할 수 있습니다.

```bash
nc localhost 20143
a1 LOGIN jihoon@minimail.test jihoon
a2 LIST "" "*"
a3 LOGOUT
```

## 원격 서버에 접속하기

서버는 EC2에 자동 배포됩니다. 클라이언트에서 원격 서버로 접속하려면 `client/.env.development`의 `MAIL_SERVER_HOST`를 서버 주소로 바꾸고 클라이언트를 실행합니다. 서버 주소는 팀에 문의하세요.

```bash
# client/.env.development
MAIL_SERVER_HOST=<서버 주소>
```

서버 쪽 보안 그룹에서 TCP `20025`, `20110`, `20143`이 열려 있어야 합니다. DB 포트(`5432`)는 외부에 열지 않습니다.

## 설정

설정은 환경변수 파일로 받습니다. `server/.env.development`, `client/.env.development`는 저장소에 포함되지 않으며 `.env.example`을 복사해 만듭니다.

**서버 (`server/.env.development`)**

| 키 | 기본값 | 설명 |
|---|---|---|
| `DB_HOST` | `localhost` | PostgreSQL 주소 |
| `DB_PORT` | `5432` | PostgreSQL 포트 |
| `DB_NAME` | `minimail` | 데이터베이스 이름 |
| `DB_USER` | `minimail` | 데이터베이스 사용자 |
| `DB_PASSWORD` | (비어 있음, 직접 입력) | 데이터베이스 비밀번호 |
| `SMTP_PORT` | `20025` | SMTP 리스너 포트 |
| `POP3_PORT` | `20110` | POP3 리스너 포트 |
| `IMAP_PORT` | `20143` | IMAP 리스너 포트 |
| `LOG_LEVEL` | `INFO` | 로그 수준. `INFO`에서도 서버가 주고받은 줄이 `C:`/`S:`로 기록됩니다 |

**클라이언트 (`client/.env.development`)**

| 키 | 기본값 | 설명 |
|---|---|---|
| `MAIL_SERVER_HOST` | `localhost` | 접속할 서버 주소 |
| `SMTP_PORT` | `20025` | SMTP 포트 |
| `POP3_PORT` | `20110` | POP3 포트 |
| `IMAP_PORT` | `20143` | IMAP 포트 |

한 연결이 아무것도 보내지 않을 때 서버가 연결을 끊는 시간은 SMTP 5분, POP3 10분, IMAP 30분이고, 동시 연결은 최대 100개, 한 줄은 최대 65,536바이트입니다.

## 프로젝트 구조

```text
minimail
├── server/                      서버 (Gradle 모듈)
│   └── src/main/java/com/chuseok22/minimail/server/
│       ├── smtp/ pop3/ imap/    프로토콜별 명령 해석, 세션 상태, 응답 작성
│       ├── network/             TCP 서버, 세션 입출력(줄 읽기·쓰기)
│       ├── mail/ mailbox/ member/  저장소와 엔티티
│       ├── database/            커넥션 풀, 트랜잭션, Flyway
│       ├── config/ common/      환경변수 설정, 오류 코드
│       └── ServerMain.java      진입점(리스너 조립)
├── client/                      클라이언트 (Gradle 모듈)
│   └── src/main/java/com/chuseok22/minimail/client/
│       ├── smtp/ pop3/ imap/    프로토콜별 연결과 콘솔
│       ├── demo/                전체 시연
│       ├── common/ config/      공용 출력, 오류 코드, 설정
│       └── ClientMain.java      진입점(메뉴)
├── server/src/main/resources/db/migration/   DB 스키마와 시연용 계정
├── Makefile                     빌드·실행 명령
├── run-server.cmd run-client.cmd  Windows용 실행 명령
└── README_IMAP.md               IMAP 구현 범위
```

서버 내부는 프로토콜 세 개가 서로 직접 의존하지 않고, 공통 저장 계층(`mail`, `mailbox`, `member`)만 함께 씁니다.

## 배포

`main` 브랜치에 병합하면 GitHub Actions가 서버를 빌드해 Docker 이미지로 만들고, EC2에 접속해 컨테이너를 교체 실행합니다. 서버 코드가 바뀐 경우에만 배포가 실행됩니다. PR에서는 전체 빌드를 확인합니다.

## 제한 사항

- 암호화(STARTTLS)를 지원하지 않습니다. 비밀번호가 평문으로 오가므로 시연·학습용으로만 쓰세요.
- 인증은 `LOGIN`(IMAP), `USER`/`PASS`(POP3)만 지원합니다. SMTP는 인증 없이 받습니다.
- IMAP `FETCH`는 `ENVELOPE`, `BODYSTRUCTURE`, 부분 가져오기를 지원하지 않고, `\Recent` 플래그도 지원하지 않습니다. 자세한 차이는 [README_IMAP.md](README_IMAP.md)를 참고하세요.
- 메일함은 회원마다 `INBOX` · `Sent` · `Trash`로 고정이며 만들거나 지울 수 없습니다.

## 팀

과제2 2조(컴퓨터네트워크 소켓 프로그래밍 팀 프로젝트)입니다.

### 팀원별 담당과 구현 범위

저장소 계층(스키마, 저장소, 트랜잭션)은 AI 지원으로 작성했고 담당자가 검토·설명한다.

| 팀원 | 담당 | 구현 범위 |
|------|------|-----------|
| 백지훈 | IMAP | IMAP 서버(15개 명령), IMAP 클라이언트, 전체 시연, 프로젝트 기반 구성(빌드, CI/CD, 로깅, EC2 배포), PostgreSQL 저장 계층 |
| 송성조 | SMTP | SMTP 서버(8개 명령, 상태 전이), SMTP 클라이언트(메일 작성과 전송) |
| 이고은 | POP3 | POP3 서버(10개 명령), POP3 클라이언트, 공통 TCP 인터페이스(리스너, 세션, 연결 수 제한) |

## 문서

- [README_IMAP.md](README_IMAP.md): IMAP 지원 명령, 응답 규칙, RFC 3501과 다른 점, 코드 구조
- [CHANGELOG.md](CHANGELOG.md): 버전별 변경 내역

## 라이선스

[MIT](LICENSE)
