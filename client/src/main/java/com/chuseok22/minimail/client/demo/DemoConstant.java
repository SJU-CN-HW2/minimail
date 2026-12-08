package com.chuseok22.minimail.client.demo;

import com.chuseok22.minimail.client.common.SeedAccount;
import java.util.List;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * 전체 시연에서 쓰는 계정, 메일 내용, 입력어, 안내 문구. 오류 문구는 {@code ClientErrorCode}에 둔다.
 *
 * @author 백지훈
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class DemoConstant {

  // 시연 계정(시드 회원): sungjo가 보내고 koeun은 POP3, jihoon은 IMAP으로 읽는다.
  public static final String SENDER_ADDRESS = SeedAccount.SUNGJO.getAddress();
  public static final String SENDER_PASSWORD = SeedAccount.SUNGJO.getPassword();
  public static final String POP3_ADDRESS = SeedAccount.KOEUN.getAddress();
  public static final String POP3_PASSWORD = SeedAccount.KOEUN.getPassword();
  public static final String IMAP_ADDRESS = SeedAccount.JIHOON.getAddress();
  public static final String IMAP_PASSWORD = SeedAccount.JIHOON.getPassword();

  // 오류 장면에서 쓰는 존재하지 않는 수신자와 서버가 돌려주는 SMTP 오류 코드
  public static final String UNKNOWN_ADDRESS = "nobody@minimail.test";
  public static final int MAILBOX_UNAVAILABLE_CODE = 550;

  // 시연 메일 내용
  public static final String MAIL_SUBJECT = "minimail 시연 메일";
  public static final List<String> MAIL_BODY_LINES =
      List.of("안녕하세요, minimail 시연 메일입니다.", "SMTP로 보내고 POP3와 IMAP으로 읽습니다.");

  // 입력어
  public static final String FREE_INPUT_DONE = "done";
  public static final String INPUT_RUN = "";
  public static final String INPUT_FREE = "i";
  public static final String INPUT_QUIT = "q";

  // 안내 문구
  public static final String STEP_HEADER_FORMAT = "━━ [%d/%d] %s · %s ━━ %s · 상태: %s";
  public static final String INPUT_HINT = "   Enter=실행  i=직접 입력  q=종료";
  public static final String OPEN_FIRST_NOTICE = "먼저 접속 단계를 실행하세요";
  public static final String SKIP_NOTICE = "연결이 끝나 남은 단계를 건너뜁니다";
  public static final String INVALID_INPUT_NOTICE = "Enter, i, q 중에서 입력하세요";
  public static final String FAILURE_PREFIX = "실패: ";
  public static final String NO_MAIL_NOTICE = "받은 메일이 없어 건너뜁니다(SMTP 전달을 확인하세요)";
  public static final String INTENDED_ERROR_NOTICE = "의도한 오류 응답입니다";
  public static final String FREE_INPUT_HINT = "직접 입력 모드: 명령을 입력하세요 (빈 줄 또는 done 으로 돌아갑니다)";
}
