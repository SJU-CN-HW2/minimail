package com.chuseok22.minimail.client.mymailbox;

import java.util.List;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * 내 메일함 화면의 메뉴 번호, 보내는 명령, 안내 문구. 오류 문구는 {@code ClientErrorCode}에 둔다.
 *
 * @author 백지훈
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class MyMailboxConstant {

  // 내 메일함 메뉴 번호
  public static final int MENU_COMPOSE = 1;
  public static final int MENU_POP3_INBOX = 2;
  public static final int MENU_MAILBOX_STATUS = 3;
  public static final int MENU_OPEN_MAILBOX = 4;
  public static final int MENU_CHECK_NEW_MAIL = 5;
  public static final int MENU_FREE_INPUT = 99;
  public static final int MENU_LOGOUT = 0;
  public static final int MENU_LARGEST_NUMBER = MENU_FREE_INPUT;

  // 메일 하나를 고른 뒤의 동작 번호 (0 은 뒤로)
  public static final int MAIL_BACK = 0;
  public static final int MAIL_READ = 1;
  public static final int POP3_MAIL_DELETE = 2;
  public static final int IMAP_MAIL_MARK_SEEN = 2;
  public static final int IMAP_MAIL_MOVE_TO_TRASH = 3;
  public static final int IMAP_MAIL_DELETE = 4;

  // 메일함 이름
  public static final String TRASH_MAILBOX = "Trash";

  // 보내는 명령
  public static final String LIST_ALL_MAILBOXES = "LIST \"\" \"*\"";
  public static final String STATUS_ITEMS = " (MESSAGES UNSEEN)";
  public static final String HEADER_LIST_COMMAND =
      "FETCH 1:* (FLAGS BODY.PEEK[HEADER.FIELDS (FROM SUBJECT DATE)])";
  public static final String APPEND_SENT_COMMAND = "APPEND Sent (\\Seen)";

  // 메일 쓰기 기본 문구
  public static final String DEFAULT_SUBJECT = "minimail 시연 메일";
  public static final String DEFAULT_BODY = "안녕하세요, 내 메일함에서 보낸 메일입니다.";

  // 화면 문구
  public static final String TITLE_FORMAT = "━━ 내 메일함 · %s ━━";
  public static final List<String> MAIN_MENU =
      List.of(
          "[SMTP] 1 메일 쓰기",
          "[POP3] 2 받은편지함",
          "[IMAP] 3 메일함 목록·상태   4 메일함 열기   5 새 메일 확인",
          "99 직접 입력(IMAP)   0 로그아웃");
  public static final String MENU_PROMPT = "번호를 고르세요";
  public static final String ACCOUNT_PROMPT = "로그인할 계정 번호를 고르세요 (0: 돌아가기)";
  public static final String NUMBERED_ITEM_FORMAT = "  %d. %s";
  public static final String RECIPIENT_PROMPT = "받는 사람 번호 (여러 명은 1,3)";
  public static final String SUBJECT_PROMPT = "제목 (Enter: \"" + DEFAULT_SUBJECT + "\")";
  public static final String BODY_PROMPT = "본문 한 줄 (Enter: \"" + DEFAULT_BODY + "\")";
  public static final String MAILBOX_PROMPT = "열 메일함 번호 (0: 뒤로)";
  public static final String MAIL_PROMPT = "메일 번호 (0: 뒤로)";
  public static final String POP3_MAIL_MENU = "메일 동작: 1 읽기(RETR)  2 삭제(DELE)  0 뒤로";
  public static final String IMAP_MAIL_MENU =
      "메일 동작: 1 읽기(BODY[])  2 읽음 표시  3 휴지통으로 이동  4 삭제  0 뒤로";
  public static final String IMAP_TRASH_MAIL_MENU = "메일 동작: 1 읽기(BODY[])  2 읽음 표시  4 삭제  0 뒤로";
  public static final String ACTION_PROMPT = "동작 번호";
  public static final String NO_MAIL_NOTICE = "메일이 없습니다";
  public static final String DELETE_ON_QUIT_NOTICE = "삭제 표시했습니다. 받은편지함에서 나갈 때(QUIT) 실제로 삭제됩니다";
  public static final String FREE_INPUT_NOTICE = "IMAP 명령을 입력하세요. 태그는 자동으로 붙습니다. 빈 줄을 입력하면 돌아갑니다";
  public static final String FREE_INPUT_PROMPT = "IMAP 명령:";
  public static final String LOGIN_FAILED_NOTICE = "로그인하지 못했습니다";
  public static final String INVALID_MENU_NOTICE = "없는 번호입니다";
  public static final String NUMBER_RANGE_NOTICE_FORMAT = "%d~%d 사이 숫자를 입력하세요";
  public static final String NUMBER_LIST_NOTICE_FORMAT = "%d~%d 사이 숫자를 쉼표로 구분해 입력하세요";
  public static final String FAILURE_PREFIX = "실패: ";
}
