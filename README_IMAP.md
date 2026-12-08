# IMAP 구현 범위

minimail 서버가 구현한 IMAP의 지원 범위를 정리한 문서다. 담당: 백지훈. 기준 문서: [RFC 3501](https://www.rfc-editor.org/rfc/rfc3501)(IMAP4rev1)

## 한눈에 보기

| 항목 | 값 |
|---|---|
| 포트 | 환경변수 `IMAP_PORT` (예시 값 `20143`, `server/.env.example`) |
| 접속 직후 | 서버가 먼저 `* OK IMAP4rev1 minimail ready` 를 보낸다 |
| `CAPABILITY` 응답 | `IMAP4rev1` |
| 읽기 제한 시간 | 30분 (이 시간 동안 명령이 없으면 연결을 끊는다) |
| 동시 연결 수 | 프로토콜 리스너당 최대 100 |
| 한 줄 최대 길이 | 65,536바이트 |
| 인증 | `LOGIN` (메일 주소와 비밀번호) |

## 지원 명령

| 명령 | 사용 가능한 상태 | 지원 범위 |
|---|---|---|
| `CAPABILITY` | 모든 상태 | `* CAPABILITY IMAP4rev1` 응답 |
| `NOOP` | 모든 상태 | `OK`. 메일함을 선택한 상태면 그 뒤 새로 들어온 메일을 `* n EXISTS`로 알린다 |
| `LOGOUT` | 모든 상태 | `* BYE` → `OK` → 서버가 연결 종료 |
| `LOGIN` | 로그인 전 | 주소와 비밀번호. 틀리면 없는 주소든 비밀번호든 같은 `NO` |
| `LIST` | 로그인 후, 메일함 선택 후 | reference는 빈 문자열(`""`). 패턴 `*`·`%`(둘 다 "아무 문자열"). `INBOX`만 대소문자 무시 |
| `SELECT` | 로그인 후, 메일함 선택 후 | 읽기·쓰기로 열기 |
| `EXAMINE` | 로그인 후, 메일함 선택 후 | 읽기 전용으로 열기 (`PERMANENTFLAGS ()`) |
| `STATUS` | 로그인 후, 메일함 선택 후 | `MESSAGES`, `RECENT`, `UIDNEXT`, `UIDVALIDITY`, `UNSEEN` |
| `FETCH` | 메일함 선택 후 | 번호 집합(`1`, `1:3`, `1,3`, `*`, `4:2`)과 `FLAGS`, `UID`, `INTERNALDATE`, `RFC822.SIZE`, 본문 섹션 `BODY[]`·`BODY[HEADER]`·`BODY[TEXT]`·`BODY[HEADER.FIELDS (이름 ...)]`와 각각의 `BODY.PEEK[...]` |
| `EXPUNGE` | 메일함 선택 후 (읽기·쓰기로 연 경우만) | `\Deleted` 메일을 지우고 지운 번호를 `* n EXPUNGE`로 응답(큰 번호부터). `EXAMINE`으로 열었으면 `NO` |
| `CLOSE` | 메일함 선택 후 | 읽기·쓰기로 열었으면 `\Deleted` 메일을 응답 없이 지우고, 읽기 전용이면 그냥 닫는다. 이후 로그인 상태로 돌아감 |
| `STORE` | 메일함 선택 후 (읽기·쓰기로 연 경우만) | `FLAGS`, `+FLAGS`, `-FLAGS`와 `.SILENT`. 플래그는 `\Seen`, `\Deleted`(괄호로 묶거나 나열). 바뀐 값을 `* n FETCH (FLAGS ...)`로 응답. `EXAMINE`으로 열었으면 `NO` |
| `COPY` | 메일함 선택 후 (읽기 전용으로 열어도 가능) | 번호 집합과 대상 메일함 이름. 대상이 없으면 `NO`. 여러 메일은 한 트랜잭션으로 전부 복사되거나 전부 복사되지 않는다. 본문·수신 시각·플래그는 원본 그대로 복사한다. 지금 선택한 메일함으로 복사하면 복사본이 메일 목록 끝에 붙고 `* n EXISTS`로 새 메시지 수를 알린다 |
| `APPEND` | 로그인 후, 메일함 선택 후 | `APPEND 메일함 [(플래그)] {n}`. 서버가 `+ Ready for literal data`를 보내면 본문 n바이트를 받는다. 플래그는 `\Seen`, `\Deleted`, 최대 10MB. 검증에 실패하면 `+` 없이 바로 `NO`/`BAD` |
| `UID` | 메일함 선택 후 | `UID FETCH`, `UID STORE`, `UID COPY`. 번호 집합의 숫자가 메시지 번호 대신 UID |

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
| `BAD` | 명령 자체가 잘못됨: 문법 오류, 모르는 명령, 현재 상태에서 쓸 수 없는 명령, 범위를 벗어난 메시지 번호 |

- 태그를 알 수 있으면 그 태그로, 알 수 없으면 `*`로 응답한다.
- 소켓 오류와 시간 초과는 응답하지 않고 연결을 정리한다.
