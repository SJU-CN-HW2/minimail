# Changelog

**현재 버전:** 0.10.3  
**마지막 업데이트:** 2026-12-08T12:28:32Z  

---

## [0.10.3] - 2026-12-08

**📝 문서**
- Java 소스에 팀 정보와 파일별 담당자(@author) 표기

---

## [0.10.2] - 2026-12-08

**🔧 변경사항**
- Claude 에이전트 문서를 git 추적에서 제외

---

## [0.10.1] - 2026-12-08

**📝 문서**
- README에서 배포·제한 사항·원격 접속 안내를 지우고 프로토콜 문서 링크 갱신
- SMTP·POP3 구현 범위 문서 추가와 IMAP 문서 형식 통일

---

## [0.10.0] - 2026-12-08

**✨ 기능**
- 서버_로그_가독성_개선과_클라이언트_한글_입력_깨짐_해결 — 서버 로그를 고정 칸 형식과 C:/S: 색상으로 바꾸고 Gradle 진행 바 제거
- 전체_시연_demo_구현_SMTP_POP3_IMAP_명령을_Enter로_한_단계씩_실행 — 메인 메뉴에 POP3·전체 시연·내 메일함 연결
- 전체_시연_demo_구현_SMTP_POP3_IMAP_명령을_Enter로_한_단계씩_실행 — 내 메일함 화면 추가
- 전체_시연_demo_구현_SMTP_POP3_IMAP_명령을_Enter로_한_단계씩_실행 — IMAP 연결에 literal 읽기와 APPEND 전송 추가
- 전체_시연_demo_구현_SMTP_POP3_IMAP_명령을_Enter로_한_단계씩_실행 — 전체 시연 실행기와 프로토콜별 시연 단계 추가
- 전체_시연_demo_구현_SMTP_POP3_IMAP_명령을_Enter로_한_단계씩_실행 — IMAP APPEND 명령 추가
- 전체_시연_demo_구현_SMTP_POP3_IMAP_명령을_Enter로_한_단계씩_실행 — IMAP NOOP 새 메일 EXISTS 알림 추가
- 전체_시연_demo_구현_SMTP_POP3_IMAP_명령을_Enter로_한_단계씩_실행 — IMAP FETCH 본문·헤더 섹션을 literal로 응답
- Java_IMAP_클라이언트_구현 — ClientMain 메뉴에 IMAP 연결
- Java_IMAP_클라이언트_구현 — IMAP 직접 입력 콘솔 ImapConsole 추가
- Java_IMAP_클라이언트_구현 — IMAP 연결 ImapConnection과 응답 모델 추가
- add SMTP and POP3 listeners to ServerMain
- create_POP3 — POP3 클라이언트 접속·로그인·메일 조회 구현
- create_POP3 — POP3 서버 NOOP 명령 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — UID 명령을 핸들러에 연결
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — UID 실행 클래스 ImapUidExecutor 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — FETCH, STORE, COPY가 UID 모드로 실행되도록 변경
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — UID 집합 해석과 번호 집합 종류 enum 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — COPY 명령을 핸들러에 연결
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — COPY 실행 클래스 ImapCopyExecutor 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — 메일 여러 개를 한 트랜잭션으로 복사하는 copyAll 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — STORE 명령을 핸들러에 연결
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — STORE 실행 클래스 ImapStoreExecutor 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — STORE 플래그 변경 방식과 요청 모델 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — 지원하지 않는 플래그 오류 코드 추가
- SMTP_서버_핵심_명령_구현 — SMTP 클라이언트 메일 전송 구현
- SMTP_서버_핵심_명령_구현 — SMTP 서버 명령 처리와 상태 전이 구현
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — EXPUNGE, CLOSE 명령을 핸들러에 연결
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — CLOSE 실행 클래스 ImapCloseExecutor 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — EXPUNGE 실행 클래스 ImapExpungeExecutor 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — EXPUNGE 응답 형식 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — 읽기 전용 메일함 변경 거절과 세션 UID 목록 갱신 추가
- create_POP3 — POP3 서버 명령 처리와 상태 전이 구현
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — FETCH 명령을 핸들러에 연결
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — FETCH 실행 클래스 ImapFetchExecutor 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — FETCH 응답 형식 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — FETCH 데이터 항목 정의 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — FETCH 메시지 번호 집합 해석 ImapSequenceSetResolver 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — STATUS 명령을 핸들러에 연결
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — STATUS 실행 클래스 ImapStatusExecutor 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — STATUS 응답 형식 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — STATUS 조회 항목 enum ImapMailboxStatusItem 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — SELECT·EXAMINE 명령을 핸들러에 연결
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — SELECT·EXAMINE 실행 클래스 ImapSelectExecutor 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — 세션에 메일함 선택 상태와 로그인 상태 검증 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — SELECT·EXAMINE 응답 형식과 상수 추가
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — IMAP LIST 명령을 핸들러에 연결
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — LIST 실행 클래스 ImapListExecutor 추가
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — LIST 응답 형식과 오류 코드 추가
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — ServerMain에서 IMAP 리스너 시작
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — IMAP 리스너 ImapListener 추가
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — IMAP LOGIN 명령 추가
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — IMAP 세션 상태(ImapSessionState, ImapSessionContext) 추가
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — 서버 프로토콜 목록 enum ServerProtocol 추가
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — LOGIN용 IMAP 오류 코드(상태 오류, 로그인 실패) 추가
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — IMAP 핸들러 ImapHandler 추가 (CAPABILITY, NOOP, LOGOUT)
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — IMAP 명령 파서 ImapCommandParser 추가
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — IMAP 응답 상수 ImapConstant 추가
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — IMAP 명령 요청 모델 ImapCommand 추가
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — IMAP 지원 명령 enum ImapCommandType 추가
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — IMAP 오류 코드 추가
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — 문자열 null 및 공백 검사 유틸 StringUtils 추가
- ERROR처리 단순화
- PostgreSQL_저장_계층_스키마_저장소_트랜잭션_추가 — 시드 테스트 계정을 koeun·jihoon·sungjo로 변경
- common_TCP_interface — 공통 TCP 인터페이스(ProtocolHandler, Session, TcpServer)와 ServerErrorCode 기반 연결 오류 처리 추가
- PostgreSQL_저장_계층_스키마_저장소_트랜잭션_추가 — mail 저장소 추가
- PostgreSQL_저장_계층_스키마_저장소_트랜잭션_추가 — member·mailbox 저장소 추가
- PostgreSQL_저장_계층_스키마_저장소_트랜잭션_추가 — 스키마와 데모 시드 마이그레이션 추가
- PostgreSQL_저장_계층_스키마_저장소_트랜잭션_추가 — 트랜잭션 관리자와 DB 오류 코드 추가
- 서버_클라이언트_기본_코드_골격_추가 — 클라이언트 설정 로딩과 진입점 추가
- 서버_클라이언트_기본_코드_골격_추가 — 서버 시작 조립(DB 풀, Flyway 마이그레이션) 추가
- 서버_클라이언트_기본_코드_골격_추가 — 서버 환경변수 설정 로딩과 검증 추가
- 서버_클라이언트_기본_코드_골격_추가 — 서버 공통 예외 ErrorCode와 MailServerException 추가

**🐛 수정**
- 서버_로그_가독성_개선과_클라이언트_한글_입력_깨짐_해결 — 클라이언트 실행 시 터미널 IUTF8을 켜 백스페이스로 한글이 깨지지 않게 함
- Java_IMAP_클라이언트_구현 — ClientErrorCode enum 문법 오류를 고치고 IMAP 클라이언트용 오류 코드와 공용 출력 ExchangePrinter 추가
- remove unused error message in ServerErrorCode.java
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — 선택한 메일함으로 COPY하면 EXISTS를 알리고 복사본을 세션 목록에 반영
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — 줄 끝 없이 끊긴 마지막 줄을 명령으로 실행하지 않고 버리도록 변경
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — 세션 UID 목록을 복사해 보관하고 로그아웃 때 메일함 선택 해제
- common_TCP_interface — 핸들러 생성을 try 안으로 옮기고 줄 길이 기준을 +2로 변경

**📝 문서**
- README에 Windows 실행 방법 추가
- README 개편과 IMAP 지원 범위 갱신
- README_IMAP.md의 RFC와 다른 점에 검증에서 확인한 차이 반영
- README_IMAP.md에 선택한 메일함으로 COPY할 때의 EXISTS 알림 반영
- README_IMAP.md에 UID 반영
- README_IMAP.md에 COPY 반영
- README_IMAP.md에 STORE 반영
- README_IMAP.md 코드 구조를 명령별 패키지 기준으로 수정
- flagList 주석 예시의 역슬래시 정정
- ImapSequenceSetResolver 변환 설명 주석 추가
- README_IMAP.md에 EXPUNGE, CLOSE 반영
- create_POP3 — Pop3Handler 명령별 C:/S: 예시 주석 추가
- IMAP 구현 범위 문서 README_IMAP.md 추가
- SELECT 응답 예시와 오류 번역 주석 정정
- 테스트 코드 추적 제외에 맞춰 테스트 규칙 문서 수정
- ImapCommandType 명령어별 설명 주석 추가
- IMAP 주석 오타 수정
- readme에서 시연용 계정 절 제거
- 저장 계층 작성 규칙과 시연용 계정 반영
- lombok 사용 범위와 지양 목록 규칙 추가
- 오류 처리 규칙에 ServerErrorCode와 ClientErrorCode 반영
- db 테스트를 작성하지 않는 테스트 규칙으로 정리
- readme 골격 추가
- 프로젝트 규칙 문서 정리
- add project CLAUDE.md

**♻️ 리팩토링**
- create_POP3 — Pop3Command의 미사용 description 필드를 주석으로 변경
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — FETCH 플래그 목록 작성을 ImapReplyWriter로 공용화
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — IMAP 실행 클래스를 명령별 패키지로 분리
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — IMAP 패키지 구조 재편
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — LIST가 공용 로그인 상태 검증을 쓰도록 변경
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — 응답 작성을 reply 패키지로 분리
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — 세션 상태 검증이 여러 상태를 받도록 확장
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — 인자 개수 검증을 ImapCommand에 추가
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — Mailbox record 서식 정리
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — INBOX 이름을 MailboxConstant로 분리
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — imap 패키지를 command와 session으로 분리
- 서버_클라이언트_기본_코드_골격_추가 — 클라이언트 코드에 Lombok 적용
- 서버_클라이언트_기본_코드_골격_추가 — 서버 코드에 Lombok 적용
- 서버_클라이언트_기본_코드_골격_추가 — 클라이언트 오류 코드와 메시지를 ClientErrorCode로 중앙화
- 서버_클라이언트_기본_코드_골격_추가 — 서버 오류 코드와 메시지를 ServerErrorCode로 중앙화

**🔧 변경사항**
- Windows용 서버·클라이언트 실행 스크립트 추가
- 테스트 코드를 git 추적에서 제외
- 프로토콜 기본 포트를 5자리 커스텀 포트로 변경
- lombok 의존성 추가
- gitignore에 작업 보고서 폴더 추가
- 배포 스크립트에 sudo 실행과 arm64 이미지 빌드 반영
- dbTest 태스크와 db 태그 제외 설정 제거
- 서버 ec2 자동 배포 워크플로우 추가
- pr 빌드·테스트 워크플로우 추가
- logback 로깅 설정 추가
- gradle 멀티 모듈 빌드 구성
- gitignore에 이슈 초안·계획 문서·gradle 산출물 경로 추가
- add github issue and pr templates
- add .gitignore
- add version.yml
- add github workflows and release scripts
- Initial commit

---

## [0.9.0] - 2026-12-07

**✨ 기능**
- 전체_시연_demo_구현_SMTP_POP3_IMAP_명령을_Enter로_한_단계씩_실행 — 메인 메뉴에 POP3·전체 시연·내 메일함 연결
- 전체_시연_demo_구현_SMTP_POP3_IMAP_명령을_Enter로_한_단계씩_실행 — 내 메일함 화면 추가
- 전체_시연_demo_구현_SMTP_POP3_IMAP_명령을_Enter로_한_단계씩_실행 — IMAP 연결에 literal 읽기와 APPEND 전송 추가
- 전체_시연_demo_구현_SMTP_POP3_IMAP_명령을_Enter로_한_단계씩_실행 — 전체 시연 실행기와 프로토콜별 시연 단계 추가
- 전체_시연_demo_구현_SMTP_POP3_IMAP_명령을_Enter로_한_단계씩_실행 — IMAP APPEND 명령 추가
- 전체_시연_demo_구현_SMTP_POP3_IMAP_명령을_Enter로_한_단계씩_실행 — IMAP NOOP 새 메일 EXISTS 알림 추가
- 전체_시연_demo_구현_SMTP_POP3_IMAP_명령을_Enter로_한_단계씩_실행 — IMAP FETCH 본문·헤더 섹션을 literal로 응답

**📝 문서**
- README 개편과 IMAP 지원 범위 갱신

---

## [0.8.0] - 2026-12-06

**✨ 기능**
- Java_IMAP_클라이언트_구현 — ClientMain 메뉴에 IMAP 연결
- Java_IMAP_클라이언트_구현 — IMAP 직접 입력 콘솔 ImapConsole 추가
- Java_IMAP_클라이언트_구현 — IMAP 연결 ImapConnection과 응답 모델 추가

**🐛 수정**
- Java_IMAP_클라이언트_구현 — ClientErrorCode enum 문법 오류를 고치고 IMAP 클라이언트용 오류 코드와 공용 출력 ExchangePrinter 추가

---

## [0.7.0] - 2026-12-06

**✨ 기능**
- add SMTP and POP3 listeners to ServerMain

---

## [0.6.1] - 2026-12-06

**🐛 수정**
- remove unused error message in ServerErrorCode.java

---

## [0.6.0] - 2026-12-06

**✨ 기능**
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — UID 명령을 핸들러에 연결
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — UID 실행 클래스 ImapUidExecutor 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — FETCH, STORE, COPY가 UID 모드로 실행되도록 변경
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — UID 집합 해석과 번호 집합 종류 enum 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — COPY 명령을 핸들러에 연결
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — COPY 실행 클래스 ImapCopyExecutor 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — 메일 여러 개를 한 트랜잭션으로 복사하는 copyAll 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — STORE 명령을 핸들러에 연결
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — STORE 실행 클래스 ImapStoreExecutor 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — STORE 플래그 변경 방식과 요청 모델 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — 지원하지 않는 플래그 오류 코드 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — EXPUNGE, CLOSE 명령을 핸들러에 연결
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — CLOSE 실행 클래스 ImapCloseExecutor 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — EXPUNGE 실행 클래스 ImapExpungeExecutor 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — EXPUNGE 응답 형식 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — 읽기 전용 메일함 변경 거절과 세션 UID 목록 갱신 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — FETCH 명령을 핸들러에 연결
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — FETCH 실행 클래스 ImapFetchExecutor 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — FETCH 응답 형식 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — FETCH 데이터 항목 정의 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — FETCH 메시지 번호 집합 해석 ImapSequenceSetResolver 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — STATUS 명령을 핸들러에 연결
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — STATUS 실행 클래스 ImapStatusExecutor 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — STATUS 응답 형식 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — STATUS 조회 항목 enum ImapMailboxStatusItem 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — SELECT·EXAMINE 명령을 핸들러에 연결
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — SELECT·EXAMINE 실행 클래스 ImapSelectExecutor 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — 세션에 메일함 선택 상태와 로그인 상태 검증 추가
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — SELECT·EXAMINE 응답 형식과 상수 추가
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — IMAP LIST 명령을 핸들러에 연결
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — LIST 실행 클래스 ImapListExecutor 추가
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — LIST 응답 형식과 오류 코드 추가
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — ServerMain에서 IMAP 리스너 시작
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — IMAP 리스너 ImapListener 추가
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — IMAP LOGIN 명령 추가
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — IMAP 세션 상태(ImapSessionState, ImapSessionContext) 추가
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — 서버 프로토콜 목록 enum ServerProtocol 추가
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — LOGIN용 IMAP 오류 코드(상태 오류, 로그인 실패) 추가
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — IMAP 핸들러 ImapHandler 추가 (CAPABILITY, NOOP, LOGOUT)
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — IMAP 명령 파서 ImapCommandParser 추가
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — IMAP 응답 상수 ImapConstant 추가
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — IMAP 명령 요청 모델 ImapCommand 추가
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — IMAP 지원 명령 enum ImapCommandType 추가
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — IMAP 오류 코드 추가
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — 문자열 null 및 공백 검사 유틸 StringUtils 추가

**🐛 수정**
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — 선택한 메일함으로 COPY하면 EXISTS를 알리고 복사본을 세션 목록에 반영
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — 줄 끝 없이 끊긴 마지막 줄을 명령으로 실행하지 않고 버리도록 변경
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — 세션 UID 목록을 복사해 보관하고 로그아웃 때 메일함 선택 해제

**📝 문서**
- README_IMAP.md의 RFC와 다른 점에 검증에서 확인한 차이 반영
- README_IMAP.md에 선택한 메일함으로 COPY할 때의 EXISTS 알림 반영
- README_IMAP.md에 UID 반영
- README_IMAP.md에 COPY 반영
- README_IMAP.md에 STORE 반영
- README_IMAP.md 코드 구조를 명령별 패키지 기준으로 수정
- flagList 주석 예시의 역슬래시 정정
- ImapSequenceSetResolver 변환 설명 주석 추가
- README_IMAP.md에 EXPUNGE, CLOSE 반영
- IMAP 구현 범위 문서 README_IMAP.md 추가
- SELECT 응답 예시와 오류 번역 주석 정정
- 테스트 코드 추적 제외에 맞춰 테스트 규칙 문서 수정
- ImapCommandType 명령어별 설명 주석 추가
- IMAP 주석 오타 수정

**♻️ 리팩토링**
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — FETCH 플래그 목록 작성을 ImapReplyWriter로 공용화
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — IMAP 실행 클래스를 명령별 패키지로 분리
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — IMAP 패키지 구조 재편
- 메일함_열기와_메일_읽기_명령_구현_SELECT_EXAMINE_STATUS_FETCH — LIST가 공용 로그인 상태 검증을 쓰도록 변경
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — 응답 작성을 reply 패키지로 분리
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — 세션 상태 검증이 여러 상태를 받도록 확장
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — 인자 개수 검증을 ImapCommand에 추가
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — Mailbox record 서식 정리
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — INBOX 이름을 MailboxConstant로 분리
- IMAP_핵심_명령_구현_RFC_3501_부분_구현 — imap 패키지를 command와 session으로 분리

**🔧 변경사항**
- 테스트 코드를 git 추적에서 제외

---

## [0.5.0] - 2026-12-06

**✨ 기능**
- create_POP3 — POP3 클라이언트 접속·로그인·메일 조회 구현
- create_POP3 — POP3 서버 NOOP 명령 추가
- create_POP3 — POP3 서버 명령 처리와 상태 전이 구현

**📝 문서**
- create_POP3 — Pop3Handler 명령별 C:/S: 예시 주석 추가

**♻️ 리팩토링**
- create_POP3 — Pop3Command의 미사용 description 필드를 주석으로 변경

---

## [0.4.0] - 2026-12-06

**✨ 기능**
- SMTP_서버_핵심_명령_구현 — SMTP 클라이언트 메일 전송 구현
- SMTP_서버_핵심_명령_구현 — SMTP 서버 명령 처리와 상태 전이 구현

---

## [0.3.0] - 2026-11-28

**✨ 기능**
- ERROR처리 단순화
- common_TCP_interface — 공통 TCP 인터페이스(ProtocolHandler, Session, TcpServer)와 ServerErrorCode 기반 연결 오류 처리 추가

**🐛 수정**
- common_TCP_interface — 핸들러 생성을 try 안으로 옮기고 줄 길이 기준을 +2로 변경

---

## [0.2.0] - 2026-11-24

**✨ 기능**
- PostgreSQL_저장_계층_스키마_저장소_트랜잭션_추가 — 시드 테스트 계정을 koeun·jihoon·sungjo로 변경
- PostgreSQL_저장_계층_스키마_저장소_트랜잭션_추가 — mail 저장소 추가
- PostgreSQL_저장_계층_스키마_저장소_트랜잭션_추가 — member·mailbox 저장소 추가
- PostgreSQL_저장_계층_스키마_저장소_트랜잭션_추가 — 스키마와 데모 시드 마이그레이션 추가
- PostgreSQL_저장_계층_스키마_저장소_트랜잭션_추가 — 트랜잭션 관리자와 DB 오류 코드 추가

**📝 문서**
- readme에서 시연용 계정 절 제거
- 저장 계층 작성 규칙과 시연용 계정 반영

---

## [0.1.1] - 2026-11-24

**🔧 변경사항**
- 프로토콜 기본 포트를 5자리 커스텀 포트로 변경

---

## [0.1.0] - 2026-11-24

**✨ 기능**
- 서버_클라이언트_기본_코드_골격_추가 — 클라이언트 설정 로딩과 진입점 추가
- 서버_클라이언트_기본_코드_골격_추가 — 서버 시작 조립(DB 풀, Flyway 마이그레이션) 추가
- 서버_클라이언트_기본_코드_골격_추가 — 서버 환경변수 설정 로딩과 검증 추가
- 서버_클라이언트_기본_코드_골격_추가 — 서버 공통 예외 ErrorCode와 MailServerException 추가

**📝 문서**
- lombok 사용 범위와 지양 목록 규칙 추가
- 오류 처리 규칙에 ServerErrorCode와 ClientErrorCode 반영

**♻️ 리팩토링**
- 서버_클라이언트_기본_코드_골격_추가 — 클라이언트 코드에 Lombok 적용
- 서버_클라이언트_기본_코드_골격_추가 — 서버 코드에 Lombok 적용
- 서버_클라이언트_기본_코드_골격_추가 — 클라이언트 오류 코드와 메시지를 ClientErrorCode로 중앙화
- 서버_클라이언트_기본_코드_골격_추가 — 서버 오류 코드와 메시지를 ServerErrorCode로 중앙화

**🔧 변경사항**
- lombok 의존성 추가

---

## [0.0.4] - 2026-11-23

**📝 문서**
- db 테스트를 작성하지 않는 테스트 규칙으로 정리
- readme 골격 추가
- 프로젝트 규칙 문서 정리

**🔧 변경사항**
- gitignore에 작업 보고서 폴더 추가
- 배포 스크립트에 sudo 실행과 arm64 이미지 빌드 반영
- dbTest 태스크와 db 태그 제외 설정 제거
- 서버 ec2 자동 배포 워크플로우 추가
- pr 빌드·테스트 워크플로우 추가
- logback 로깅 설정 추가
- gradle 멀티 모듈 빌드 구성
- gitignore에 이슈 초안·계획 문서·gradle 산출물 경로 추가

---

## [0.0.3] - 2026-11-23

**🔧 변경사항**
- add github issue and pr templates

---

## [0.0.2] - 2026-11-23

**📝 문서**
- add project CLAUDE.md

**🔧 변경사항**
- add .gitignore
- add version.yml
- add github workflows and release scripts
- Initial commit

---

