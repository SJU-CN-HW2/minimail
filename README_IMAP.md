# IMAP 구현 범위

minimail 서버가 구현한 IMAP의 **지원 범위와 구조**를 정리한 문서다. 담당: 백지훈.

- IMAP 프로토콜 자체의 설명이 아니라 **우리가 구현한 부분**을 기록한다. 기준 문서는 [RFC 3501](https://www.rfc-editor.org/rfc/rfc3501)(IMAP4rev1)이고, 전체 구현이 아니라 과제용 부분 구현이다.
- 작성 기준: 2026-12-04, 브랜치 `#13`(`SELECT`·`EXAMINE`·`STATUS`·`FETCH` 구현 중). 코드와 이 문서가 다르면 코드가 맞다.
- 2026-12-08 갱신(#20 브랜치): `FETCH` 본문·헤더 섹션, `APPEND`, `NOOP` 새 메일 알림 추가.
- 이슈·PR: 상위 [#9](https://github.com/SJU-CN-HW2/minimail/issues/9), 접속·`LOGIN`·`LIST` [PR #12](https://github.com/SJU-CN-HW2/minimail/pull/12), 메일함 열기와 읽기 [#13](https://github.com/SJU-CN-HW2/minimail/issues/13), 메일 변경 [#14](https://github.com/SJU-CN-HW2/minimail/issues/14), 클라이언트 [#15](https://github.com/SJU-CN-HW2/minimail/issues/15), `\Recent` [#16](https://github.com/SJU-CN-HW2/minimail/issues/16)

## 한눈에 보기

| 항목 | 값 |
|---|---|
| 포트 | 환경변수 `IMAP_PORT` (예시 값 `20143`, `server/.env.example`) |
| 접속 직후 | 서버가 먼저 `* OK IMAP4rev1 minimail ready` 를 보낸다 |
| 지원 확장 | 없음. `CAPABILITY` 응답은 `IMAP4rev1` 하나 |
| 읽기 제한 시간 | 30분 (이 시간 동안 명령이 없으면 연결을 끊는다) |
| 동시 연결 수 | 프로토콜 리스너당 최대 100 |
| 한 줄 최대 길이 | 65,536바이트 |
| 인증 | `LOGIN` 평문. 암호화(`STARTTLS`)는 미지원 |

## 지원 명령

| 명령 | 사용 가능한 상태 | 지원 범위 | 구현 |
|---|---|---|---|
| `CAPABILITY` | 모든 상태 | `* CAPABILITY IMAP4rev1` 응답 | PR #12 |
| `NOOP` | 모든 상태 | `OK`. 메일함을 선택한 상태면 그 뒤 새로 들어온 메일을 `* n EXISTS`로 알린다(삭제는 알리지 않음) | PR #12, #20 |
| `LOGOUT` | 모든 상태 | `* BYE` → `OK` → 서버가 연결 종료 | PR #12 |
| `LOGIN` | 로그인 전 | 주소와 비밀번호. 틀리면 없는 주소든 비밀번호든 같은 `NO` | PR #12 |
| `LIST` | 로그인 후, 메일함 선택 후 | reference는 빈 문자열만. 패턴 `*`·`%`(둘 다 "아무 문자열"). `INBOX`만 대소문자 무시 | PR #12 |
| `SELECT` | 로그인 후, 메일함 선택 후 | 읽기·쓰기로 열기 | #13 |
| `EXAMINE` | 로그인 후, 메일함 선택 후 | 읽기 전용으로 열기 (`PERMANENTFLAGS ()`) | #13 |
| `STATUS` | 로그인 후, 메일함 선택 후 | `MESSAGES`, `RECENT`(항상 0), `UIDNEXT`, `UIDVALIDITY`, `UNSEEN` | #13 |
| `FETCH` | 메일함 선택 후 | 번호 집합(`1`, `1:3`, `1,3`, `*`, `4:2`)과 `FLAGS`, `UID`, `INTERNALDATE`, `RFC822.SIZE`, 본문 섹션 `BODY[]`·`BODY[HEADER]`·`BODY[TEXT]`·`BODY[HEADER.FIELDS (이름 ...)]`와 각각의 `BODY.PEEK[...]` | #13, #20 |
| `EXPUNGE` | 메일함 선택 후 (읽기·쓰기로 연 경우만) | `\Deleted` 메일을 지우고 지운 번호를 `* n EXPUNGE`로 응답(큰 번호부터). `EXAMINE`으로 열었으면 `NO` | #13 |
| `CLOSE` | 메일함 선택 후 | 읽기·쓰기로 열었으면 `\Deleted` 메일을 응답 없이 지우고, 읽기 전용이면 그냥 닫는다. 이후 로그인 상태로 돌아감 | #13 |
| `STORE` | 메일함 선택 후 (읽기·쓰기로 연 경우만) | `FLAGS`, `+FLAGS`, `-FLAGS`와 `.SILENT`. 플래그는 `\Seen`, `\Deleted`(괄호로 묶거나 나열). 바뀐 값을 `* n FETCH (FLAGS ...)`로 응답. `EXAMINE`으로 열었으면 `NO` | #13 |
| `COPY` | 메일함 선택 후 (읽기 전용으로 열어도 가능) | 번호 집합과 대상 메일함 이름. 대상이 없으면 `NO`(`CREATE`가 없어 `[TRYCREATE]`는 붙이지 않음). 여러 메일은 한 트랜잭션으로 전부 복사되거나 전부 복사되지 않는다. 본문·수신 시각·플래그는 원본 그대로, `\Recent`는 미지원. 지금 선택한 메일함으로 복사하면 복사본이 메일 목록 끝에 붙고 `* n EXISTS`로 새 메시지 수를 알린다 | #13 |
| `APPEND` | 로그인 후, 메일함 선택 후 | `APPEND 메일함 [(플래그)] {n}`. 서버가 `+ Ready for literal data`를 보내면 본문 n바이트를 받는다. 플래그는 `\Seen`, `\Deleted`, 최대 10MB. 날짜 인자는 `BAD`. 검증에 실패하면 `+` 없이 바로 `NO`/`BAD` | #20 |
| `UID` | 메일함 선택 후 | `UID FETCH`, `UID STORE`, `UID COPY`. 번호 집합의 숫자가 메시지 번호 대신 UID. `UID SEARCH`, `UID EXPUNGE` 등 다른 명령은 `BAD` | #13 |
| 그 밖의 명령 (`SEARCH`, `CREATE` 등) | - | 지원 계획 없음. `BAD` 응답 | - |

## 세션 상태

```
접속 ──▶ NOT_AUTHENTICATED ──LOGIN──▶ AUTHENTICATED ──SELECT/EXAMINE──▶ SELECTED ──LOGOUT──▶ LOGOUT(연결 종료)
                                           ▲                                │
                                           └──── 새 SELECT/EXAMINE 실패 ─────┘
```

- 각 명령은 시작할 때 현재 상태를 검사하고, 맞지 않으면 `BAD`로 거절한다.
- `SELECT`·`EXAMINE`을 시작하면 이전에 선택한 메일함이 먼저 해제된다. 새 메일함을 못 열면(없는 메일함 등) 선택된 메일함 없이 로그인 상태(`AUTHENTICATED`)로 돌아간다.
- `CLOSE`는 선택한 메일함을 닫고 로그인 상태(`AUTHENTICATED`)로 돌아간다.
- 이미 로그인한 상태의 `LOGIN`은 `BAD`다.

## 응답 규칙

| 응답 | 언제 |
|---|---|
| `OK` | 명령 성공 |
| `NO` | 문법은 맞지만 처리하지 못함: 로그인 실패, 없는 메일함, 비어 있지 않은 `LIST` reference, 지원하지 않는 `FETCH` 항목, 읽기 전용으로 연 메일함의 변경, 지원하지 않는 플래그, `APPEND` 크기 초과, 서버 내부 오류(내부 정보 없는 일반 문구) |
| `BAD` | 명령 자체가 잘못됨: 문법 오류, 모르는·미구현 명령, 현재 상태에서 쓸 수 없는 명령, 범위를 벗어난 메시지 번호 |

- 태그를 알 수 있으면 그 태그로, 알 수 없으면 `*`로 응답한다.
- 소켓 오류와 시간 초과는 응답하지 않고 연결을 정리한다.
- 오류 문구는 한국어다. RFC는 ASCII 문구를 권장한다.

## 메일함과 메시지 번호

- 메일함 이름은 계정마다 `INBOX`, `Sent`, `Trash` 세 개다(시드 데이터 기준). 하위 메일함(계층)은 없어서 `LIST`는 구분자를 `NIL`로 응답한다.
- **메시지 번호**는 메일함을 열었을 때 메일의 순서(1부터)이고, **UID**는 메일마다 붙는 고유 번호다. 메일을 지워도 UID는 다시 쓰지 않는다.
- `UIDVALIDITY`는 메일함이 만들어진 시각(초)이고, `UIDNEXT`는 다음에 받을 메일의 UID다.
- `SELECT` 때 그 시점의 UID 목록만 세션에 보관한다. `FETCH`는 번호를 이 목록으로 UID로 바꾼 뒤 DB에서 **최신 값**을 읽는다.
- 다른 세션이 `SELECT` 이후에 지운 메일은 `FETCH`에서 건너뛴다. 삭제는 알려 주지 않는다(`EXPUNGE`는 이 세션이 `EXPUNGE`를 실행했을 때만 응답). `SELECT` 이후 새로 들어온 메일은 `NOOP`을 보내면 UID 목록 끝에 붙고 `* n EXISTS`로 알린다.
- `EXPUNGE`·`CLOSE`는 메일함 안의 `\Deleted` 메일을 모두 지운다. 이 세션이 `SELECT`한 뒤 다른 세션이 표시한 메일도 지워지고, 이 세션의 목록에 없는 메일은 `* n EXPUNGE` 응답에 나오지 않는다.
- `UID FETCH`, `UID STORE`, `UID COPY`는 번호 집합을 UID로 해석한다. 이 세션의 UID 목록에 없는 UID(`SELECT` 이후 새로 온 메일 포함)는 오류 없이 무시하고, `*`는 가장 큰 UID다. 응답의 `* n FETCH`에서 `n`은 항상 메시지 번호이고, `UID` 응답에는 `UID` 항목이 항상 들어간다(RFC 3501 §6.4.8).
- 플래그는 `\Seen`, `\Deleted` 두 개만 지원한다. `STORE`로 바꿀 수 있고, `\Recent`를 포함한 그 밖의 플래그는 `NO`다.

### `SELECT` 응답

```
* FLAGS (\Seen \Deleted)
* 3 EXISTS
* 0 RECENT
* OK [UNSEEN 2] First unseen message
* OK [UIDVALIDITY 1796319153] UIDs valid
* OK [UIDNEXT 4] Predicted next UID
* OK [PERMANENTFLAGS (\Seen \Deleted)] Permanent flags
A1 OK [READ-WRITE] SELECT completed
```

- `UNSEEN`은 안 읽은 메일이 있을 때만 보내고, 값은 **첫 번째 안 읽은 메일의 번호**다. `STATUS`의 `UNSEEN`(안 읽은 메일의 **개수**)과 뜻이 다르다.
- `EXAMINE`은 같은 응답에 `[READ-ONLY]`와 `PERMANENTFLAGS ()`를 쓴다.

### `FETCH` 규칙

- 번호가 0이거나 메시지 수보다 크면 `BAD`다. 메일이 하나도 없는 메일함에서는 `1:*`도 `BAD`다.
- 항목은 하나면 괄호를 생략할 수 있고(`FETCH 1 FLAGS`), 여럿이면 괄호가 필요하다. 응답은 요청한 순서대로 한다.
- 본문 섹션은 literal(`BODY[] {바이트수}` 다음 줄부터 원문)로 응답 끝에 붙는다. 응답 이름에서 `.PEEK`는 빠진다.
- `.PEEK`가 아닌 본문 섹션을 `SELECT`로 연 메일함에서 읽으면 `\Seen`이 켜지고, 이번에 켜진 메일은 `FLAGS`를 함께 보낸다. `EXAMINE`으로 열었으면 켜지 않는다.
- `HEADER.FIELDS`는 이름이 일치하는(대소문자 무시) 헤더 줄과 그 접힌 줄, 끝의 빈 줄을 보낸다.
- `ENVELOPE`, `BODYSTRUCTURE`, 그 밖의 섹션(`BODY[1]`, `HEADER.FIELDS.NOT`), 부분 가져오기(`BODY[]<0.10>`), `ALL`·`FAST`·`FULL`은 미지원이라 `NO`다. 일부만 지원해도 부분 응답 없이 `NO`만 응답한다.
- `INTERNALDATE`는 `" 3-Dec-2026 09:08:07 +0000"` 형식(UTC)이다.

## RFC 3501과 다른 점, 아직 안 된 것

| 구분 | 내용 |
|---|---|
| 보안 | `STARTTLS`와 `LOGINDISABLED` 미지원. 암호화 없이 평문 `LOGIN`을 허용한다 |
| 로그 | 서버가 받은 줄을 INFO로 기록하므로 `LOGIN`의 비밀번호도 로그에 남는다(마스킹하지 않기로 팀 결정) |
| `\Recent` | 저장하지 않아 `RECENT`는 항상 0 (이슈 #16) |
| `FETCH` 본문 | `ENVELOPE`, `BODYSTRUCTURE`, 부분 가져오기, `HEADER.FIELDS.NOT`, MIME 파트 번호 섹션은 미지원. 본문 literal은 공통 `Session`의 줄 쓰기로 보내므로, 저장된 원문이 CRLF 줄로 이뤄져 있다는 전제(SMTP 저장과 `APPEND` 정규화가 보장)에 기대 바이트 수를 맞춘다 |
| 인자 리터럴 | `{n}` 인자는 `APPEND`의 마지막 인자로만 받는다. 다른 명령의 literal과 `LITERAL+`(`{n+}`)는 `BAD` |
| `APPEND` | 날짜 인자 미지원(`BAD`). 저장할 때 줄 끝을 CRLF로 맞추므로 받은 바이트와 저장된 바이트가 다를 수 있다. 응답에 `APPENDUID`(UIDPLUS 확장)는 없다 |
| 변화 알림 | `NOOP`에서만 새 메일(`EXISTS`)을 알린다. 다른 세션의 삭제(`EXPUNGE`)와 플래그 변경은 알리지 않는다 |
| 대괄호 | atom 안의 `[`는 짝이 되는 `]`까지 한 토큰으로 읽는다. 짝이 없으면 `BAD`(예: `[`가 든 비밀번호는 따옴표로 보내야 한다) |
| 클라이언트 literal | Java 클라이언트는 literal을 줄 단위로 읽어 줄마다 UTF-8 바이트 + 2를 센다. 줄 가운데에 CR 단독 문자가 든 메일은 경계가 어긋날 수 있다. 직접 입력에서 서버가 `+`를 보내면 본문을 보낼 수 없어 연결을 닫는다 |
| `LIST` | reference가 비어 있지 않으면 `NO`. 메일함 계층 없음 |
| 지원하지 않는 플래그 | `STORE`에서 `\Seen`, `\Deleted` 밖의 플래그는 명령 전체를 `NO`로 거절한다. RFC는 이 경우 변경을 무시하거나 그 세션 동안만 저장하도록 한다(§7.1 `PERMANENTFLAGS`) |
| 태그 문자 | 태그는 `[A-Za-z0-9._-]`만 받는다. RFC는 `+`를 뺀 ASTRING-CHAR 전체를 허용한다. 그 밖의 문자(`a#1`, `a:1`)가 든 태그는 태그 없는 `* BAD`로 답한다 |
| 관대한 입력 | 앞 공백, 탭 구분, 번호의 앞자리 0(`FETCH 01`), 따옴표 문자열이 atom·괄호 자리에 오는 입력(`"NOOP"`)을 `OK`로 받는다. RFC는 `BAD` |
| `FETCH` 항목 괄호 | 대괄호 밖의 중첩 괄호(`FETCH 1 ((FLAGS))`)는 `NO`로 답한다 |
| 문법 오류 `SELECT` | 인자가 틀린 `SELECT`·`EXAMINE`은 `BAD`로 거절하고 이전에 선택한 메일함을 유지한다 |
| 긴 줄 | 한 줄이 65,536바이트를 넘으면 응답 없이 연결을 끊는다(공통 `Session` 동작) |
| 로그 | 클라이언트 문법 오류도 ERROR로 기록한다(`ImapCommandParser`) |
| 오류 문구 | 한국어 |

## 코드 구조

```
server/src/main/java/com/chuseok22/minimail/server/imap/
├─ ImapListener        IMAP 리스너 시작과 부품 조립 (ServerMain 이 호출)
├─ ImapHandler         연결 하나의 중심. 줄을 받아 해석 → 명령별 실행 → 오류를 BAD/NO로 번역
├─ ImapConstant        응답 접두어, 인사말 등 공용 상수
├─ command/            명령 줄 해석: ImapCommandParser, ImapCommand, ImapCommandType, ImapSequenceSetResolver, ImapSequenceSetKind
├─ executor/           명령 실행. 명령마다 패키지 하나에 실행 클래스와 그 명령 전용 타입을 둔다
│  ├─ list/            LIST: ImapListExecutor
│  ├─ select/          SELECT, EXAMINE: ImapSelectExecutor
│  ├─ status/          STATUS: ImapStatusExecutor, ImapMailboxStatusItem
│  ├─ fetch/           FETCH: ImapFetchExecutor, ImapFetchDataItem, ImapFetchRequest, ImapBodySection, ImapBodySectionKind
│  ├─ expunge/         EXPUNGE: ImapExpungeExecutor
│  ├─ close/           CLOSE: ImapCloseExecutor
│  ├─ store/           STORE: ImapStoreExecutor, ImapFlagUpdateMode, ImapFlagUpdateRequest
│  ├─ copy/            COPY: ImapCopyExecutor
│  ├─ uid/             UID: ImapUidExecutor (FETCH, STORE, COPY 실행 클래스를 UID 모드로 호출)
│  ├─ append/          APPEND: ImapAppendExecutor
│  └─ noop/            NOOP: ImapNoopExecutor
├─ reply/              응답 줄 작성: ImapReplyWriter, ImapReplyStatus, ImapLiteral(본문 literal)
└─ session/            연결별 상태: ImapSessionContext, ImapSessionState
```

처리 흐름은 `ImapHandler.onLine` → `ImapCommandParser.parse`(태그·명령·인자) → `switch`로 실행 클래스 호출 → `ImapReplyWriter`로 응답이다. 오류는 `MailServerException`으로 던지고 `ImapHandler`가 한 곳에서 `BAD`/`NO`로 번역한다.

### 새 명령을 붙이는 방법

1. `ImapCommandType`에 정의된 명령을 `ImapHandler.execute`의 `switch`에 추가한다.
2. `executor/<명령>/` 패키지를 만들어 실행 클래스와 그 명령 전용 타입(인자 enum 등)을 두고(`executor/status/` 참고) `ImapListener`에서 한 번 만들어 `ImapHandler`에 넘긴다. 여러 명령이 쓰는 해석 코드는 `command/`에 둔다.
3. 응답 형식은 `ImapReplyWriter`에, 새 오류 코드는 `ServerErrorCode`와 `ImapHandler.respondToFailure`에 추가한다.
4. 이 문서의 "지원 명령" 표를 고친다.

## 직접 확인해 보기

서버를 띄우고 `nc`로 접속해서 한 줄씩 입력한다. 줄 끝은 `\n`만 보내도 `\r\n`도 서버가 처리한다. 계정은 `server/src/main/resources/db/migration/R__seed_demo_members.sql`의 시드 계정을 쓴다.

```
$ nc -C localhost 20143
* OK IMAP4rev1 minimail ready
a1 LOGIN jihoon@minimail.test <비밀번호>
a1 OK LOGIN completed
a2 LIST "" "*"
* LIST (\Noinferiors) NIL "INBOX"
* LIST (\Noinferiors) NIL "Sent"
* LIST (\Noinferiors) NIL "Trash"
a2 OK LIST completed
a3 SELECT INBOX
...
a3 OK [READ-WRITE] SELECT completed
a4 STATUS INBOX (MESSAGES UIDNEXT UNSEEN)
* STATUS "INBOX" (MESSAGES 3 UIDNEXT 4 UNSEEN 2)
a4 OK STATUS completed
a5 FETCH 1:2 (FLAGS UID RFC822.SIZE)
* 1 FETCH (FLAGS (\Seen) UID 1 RFC822.SIZE 100)
* 2 FETCH (FLAGS () UID 2 RFC822.SIZE 200)
a5 OK FETCH completed
a6 FETCH 1 BODY.PEEK[HEADER.FIELDS (FROM SUBJECT)]
* 1 FETCH (BODY[HEADER.FIELDS (FROM SUBJECT)] {45}
From: <sungjo@minimail.test>
Subject: hi

)
a6 OK FETCH completed
a7 LOGOUT
* BYE minimail closing connection
a7 OK LOGOUT completed
```

`APPEND`는 본문 바이트 수를 정확히 알아야 하므로 `nc`로 손입력하기보다 클라이언트 메뉴 `5. 내 메일함`의 메일 쓰기(보낸 뒤 자동으로 `APPEND Sent`)로 확인한다.

시드 데이터에는 메일이 없어서 `SELECT`가 `0 EXISTS`로 나온다. `STATUS`와 `FETCH` 예시처럼 메일이 있는 상태를 확인하려면 DB에 메일을 직접 넣어야 한다(SMTP로 메일을 받는 기능은 SMTP 담당 범위다).

## 문서 갱신 규칙

- 명령을 추가하거나 동작을 바꾸는 PR에서 "지원 명령" 표와 "RFC 3501과 다른 점" 표를 함께 고친다.
- 명령별 상세 설명과 응답 예시는 각 실행 클래스의 Javadoc에 있다. 이 문서에는 옮겨 적지 않는다.
