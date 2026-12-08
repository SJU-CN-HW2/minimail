package com.chuseok22.minimail.client.demo;

import com.chuseok22.minimail.client.common.ClientErrorCode;
import com.chuseok22.minimail.client.common.ExchangePrinter;
import com.chuseok22.minimail.client.common.MailClientException;
import com.chuseok22.minimail.client.config.ClientConfig;
import com.chuseok22.minimail.client.imap.ImapConnection;
import com.chuseok22.minimail.client.imap.ImapConsole;
import com.chuseok22.minimail.client.imap.ImapResponse;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;

/**
 * IMAP 시연 시나리오(19단계). jihoon이 받은 메일을 조회하고 플래그, 복사, 삭제를 해 본 뒤 {@code LOGOUT}으로 끝낸다.
 *
 * <p>오류 장면 세 개는 순서가 정해져 있다. 로그인 전 {@code FETCH}와 틀린 비밀번호 {@code LOGIN}은 정상 {@code LOGIN} 앞에,
 * 없는 메일함 {@code SELECT}는 서버가 현재 선택을 해제하므로 정상 {@code SELECT INBOX} 앞에 둔다. IMAP에서는 {@code
 * NO}/{@code BAD}도 정상 응답이므로 예외가 아니라 화면에 그대로 보인다.
 *
 * @author 백지훈
 */
@RequiredArgsConstructor
public class ImapDemo implements DemoProtocol {

  private static final String PROTOCOL_NAME = "IMAP";

  private static final String CAPABILITY_COMMAND = "CAPABILITY";
  private static final String NOOP_COMMAND = "NOOP";
  private static final String FETCH_COMMAND = "FETCH";
  private static final String LOGIN_COMMAND = "LOGIN";
  private static final String LIST_COMMAND = "LIST";
  private static final String STATUS_COMMAND = "STATUS";
  private static final String SELECT_COMMAND = "SELECT";
  private static final String STORE_COMMAND = "STORE";
  private static final String COPY_COMMAND = "COPY";
  private static final String UID_FETCH_COMMAND = "UID FETCH";
  private static final String EXPUNGE_COMMAND = "EXPUNGE";
  private static final String EXAMINE_COMMAND = "EXAMINE";
  private static final String CLOSE_COMMAND = "CLOSE";
  private static final String LOGOUT_COMMAND = "LOGOUT";

  private static final String INBOX_MAILBOX = "INBOX";
  private static final String TRASH_MAILBOX = "Trash";
  private static final String UNKNOWN_MAILBOX = "NoSuchMailbox";
  private static final String WRONG_PASSWORD = "wrong-password";
  private static final String SEEN_FLAG = "\\Seen";
  private static final String DELETED_FLAG = "\\Deleted";

  private static final String LOGIN_FORMAT = "LOGIN %s %s";
  private static final String LIST_ALL_LINE = "LIST \"\" \"*\"";
  private static final String STATUS_LINE = "STATUS INBOX (MESSAGES UIDNEXT)";
  private static final String SELECT_FORMAT = "SELECT %s";
  private static final String EXAMINE_LINE = "EXAMINE INBOX";
  private static final String FETCH_BEFORE_LOGIN_LINE = "FETCH 1 FLAGS";
  private static final String FETCH_LAST_MAIL_FORMAT = "FETCH %d (FLAGS UID)";
  private static final String STORE_FLAG_FORMAT = "STORE %d +FLAGS (%s)";
  private static final String COPY_FORMAT = "COPY %d %s";
  private static final String UID_FETCH_FORMAT = "UID FETCH %s FLAGS";

  /** {@code SELECT} 응답의 {@code * <개수> EXISTS} 줄에서 메일 개수를 뽑는다. */
  private static final Pattern EXISTS_PATTERN = Pattern.compile("^\\* (\\d+) EXISTS");

  /** {@code FETCH} 응답의 {@code UID <값>}에서 UID를 뽑는다. */
  private static final Pattern UID_PATTERN = Pattern.compile("UID (\\d+)");

  private static final int FIRST_GROUP = 1;

  private final ClientConfig config;
  private final ExchangePrinter printer;

  /** 열려 있는 연결. 첫 단계 전과 닫힌 뒤에는 {@code null}이다. */
  private ImapConnection connection;

  /** {@code SELECT INBOX}의 {@code EXISTS}로 알아낸 메일 개수이자 마지막 메일 번호. 없거나 알 수 없으면 0이다. */
  private int lastNumber;

  /** 마지막 메일의 UID. 뽑지 못했으면 {@code null}이다. */
  private String lastUid;

  @Override
  public String name() {
    return PROTOCOL_NAME;
  }

  @Override
  public List<DemoStep> steps() {
    return List.of(
        guardedStep(
            "CONNECT",
            "서버에 TCP로 접속하고 인사말(* OK)을 받는다",
            "접속 전 → NOT_AUTHENTICATED",
            this::connect),
        commandStep(
            CAPABILITY_COMMAND, "서버가 지원하는 기능 목록을 받는다", "NOT_AUTHENTICATED 유지", CAPABILITY_COMMAND),
        commandStep(NOOP_COMMAND, "아무 일도 하지 않고 연결만 확인한다", "상태 변화 없음", NOOP_COMMAND),
        errorSceneStep(
            FETCH_COMMAND,
            "로그인 전에는 메일을 읽을 수 없다(의도한 오류, BAD)",
            "NOT_AUTHENTICATED 유지",
            FETCH_BEFORE_LOGIN_LINE),
        errorSceneStep(
            LOGIN_COMMAND,
            "틀린 비밀번호는 거절된다(의도한 오류, NO)",
            "NOT_AUTHENTICATED 유지",
            loginLine(WRONG_PASSWORD)),
        commandStep(
            LOGIN_COMMAND,
            "주소 전체와 비밀번호로 로그인한다",
            "NOT_AUTHENTICATED → AUTHENTICATED",
            loginLine(DemoConstant.IMAP_PASSWORD)),
        commandStep(LIST_COMMAND, "메일함 목록을 받는다", "AUTHENTICATED 유지", LIST_ALL_LINE),
        commandStep(
            STATUS_COMMAND, "선택하지 않고 INBOX의 개수와 다음 UID를 묻는다", "AUTHENTICATED 유지", STATUS_LINE),
        errorSceneStep(
            SELECT_COMMAND,
            "없는 메일함은 거절된다(의도한 오류, NO)",
            "AUTHENTICATED 유지",
            String.format(Locale.ROOT, SELECT_FORMAT, UNKNOWN_MAILBOX)),
        guardedStep(
            SELECT_COMMAND,
            "INBOX를 읽기·쓰기로 선택하고 메일 개수를 받는다",
            "AUTHENTICATED → SELECTED",
            this::selectInbox),
        guardedStep(
            FETCH_COMMAND,
            "마지막 메일의 플래그와 UID를 읽는다",
            "SELECTED 유지",
            this::fetchLastMail),
        lastMailStep(
            STORE_COMMAND,
            "마지막 메일에 읽음(\\Seen) 플래그를 단다",
            "SELECTED 유지",
            () -> storeLine(SEEN_FLAG)),
        lastMailStep(
            COPY_COMMAND,
            "마지막 메일을 Trash로 복사한다",
            "SELECTED 유지",
            () -> String.format(Locale.ROOT, COPY_FORMAT, lastNumber, TRASH_MAILBOX)),
        lastUidStep(
            UID_FETCH_COMMAND,
            "번호가 아닌 UID로 마지막 메일의 플래그를 읽는다",
            "SELECTED 유지",
            () -> String.format(Locale.ROOT, UID_FETCH_FORMAT, lastUid)),
        lastMailStep(
            STORE_COMMAND,
            "마지막 메일에 삭제(\\Deleted) 플래그를 단다",
            "SELECTED 유지(삭제 표시만)",
            () -> storeLine(DELETED_FLAG)),
        lastMailStep(
            EXPUNGE_COMMAND, "삭제 표시한 메일을 실제로 지운다", "SELECTED 유지", () -> EXPUNGE_COMMAND),
        commandStep(
            EXAMINE_COMMAND, "INBOX를 읽기 전용으로 다시 선택한다", "SELECTED(읽기 전용)", EXAMINE_LINE),
        commandStep(CLOSE_COMMAND, "메일함 선택을 닫는다", "SELECTED → AUTHENTICATED", CLOSE_COMMAND),
        guardedStep(
            LOGOUT_COMMAND, "연결을 끝낸다", "AUTHENTICATED → LOGOUT → 종료", this::logout));
  }

  @Override
  public boolean isOpen() {
    return connection != null;
  }

  /**
   * 직접 입력 모드. 빈 줄이나 {@code done}이면 돌아온다. 서버가 {@code * BYE}로 연결을 닫으면 닫고 돌아오며, 통신 오류면
   * 안내하고 연결을 닫는다.
   */
  @Override
  public void freeInput(Scanner scanner) {
    try {
      runFreeInput(scanner);
    } catch (MailClientException exception) {
      printer.printNotice(DemoConstant.FAILURE_PREFIX + exception.getMessage());
      closeConnection();
    }
  }

  /** {@code LOGOUT}을 보내 응답을 읽고 닫는다. 이미 끊긴 연결의 실패는 무시한다. */
  @Override
  public void closeForQuit() {
    if (!isOpen()) {
      return;
    }
    try {
      exchange(LOGOUT_COMMAND);
    } catch (MailClientException ignored) {
      // 종료 정리는 최선 노력이다. LOGOUT이 실패해도 연결은 닫는다.
    } finally {
      closeConnection();
    }
  }

  private DemoStep guardedStep(
      String command, String description, String stateChange, Runnable action) {
    return new DemoStep(command, description, stateChange, () -> runGuarded(action));
  }

  /** 한 줄을 보내고 응답을 화면에 보이는 단계. */
  private DemoStep commandStep(
      String command, String description, String stateChange, String commandText) {
    return guardedStep(command, description, stateChange, () -> exchange(commandText));
  }

  /** 서버가 NO나 BAD로 거절하도록 일부러 보내는 단계. 응답을 보인 뒤 의도한 오류임을 안내한다. */
  private DemoStep errorSceneStep(
      String command, String description, String stateChange, String commandText) {
    return guardedStep(
        command,
        description,
        stateChange,
        () -> {
          exchange(commandText);
          printer.printNotice(DemoConstant.INTENDED_ERROR_NOTICE);
        });
  }

  /** 마지막 메일 번호가 필요한 단계. 메일이 없으면 안내만 하고 보내지 않는다. */
  private DemoStep lastMailStep(
      String command, String description, String stateChange, Supplier<String> commandText) {
    return guardedStep(
        command,
        description,
        stateChange,
        () -> runOrSkip(lastNumber != 0, () -> exchange(commandText.get())));
  }

  /** 마지막 메일의 UID가 필요한 단계. UID를 모르면 안내만 하고 보내지 않는다. */
  private DemoStep lastUidStep(
      String command, String description, String stateChange, Supplier<String> commandText) {
    return guardedStep(
        command,
        description,
        stateChange,
        () -> runOrSkip(lastUid != null, () -> exchange(commandText.get())));
  }

  private String loginLine(String password) {
    return String.format(Locale.ROOT, LOGIN_FORMAT, DemoConstant.IMAP_ADDRESS, password);
  }

  private String storeLine(String flag) {
    return String.format(Locale.ROOT, STORE_FLAG_FORMAT, lastNumber, flag);
  }

  /**
   * 단계 동작을 실행한다. IMAP은 NO/BAD가 예외가 아니므로 {@code MailClientException}은 모두 통신 오류다. 연결을 닫고 다시
   * 던져 실행기가 남은 단계를 건너뛰게 한다.
   */
  private void runGuarded(Runnable action) {
    try {
      action.run();
    } catch (MailClientException exception) {
      closeConnection();
      throw exception;
    }
  }

  /** 준비된 경우에만 동작을 실행한다. 아니면 안내만 한다. */
  private void runOrSkip(boolean ready, Runnable action) {
    if (!ready) {
      printer.printNotice(DemoConstant.NO_MAIL_NOTICE);
      return;
    }
    action.run();
  }

  /** 접속하고 인사말을 보인다. 서버가 {@code * BYE}로 거절하면 쓸 수 없는 연결이므로 닫는다. */
  private void connect() {
    lastNumber = 0;
    lastUid = null;
    connection = ImapConnection.open(config.mailServerHost(), config.imapPort());
    String greeting = connection.readGreeting();
    printer.printResponse(greeting);
    printer.endExchange();
    if (ImapResponse.isByeLine(greeting)) {
      closeConnection();
    }
  }

  /** {@code INBOX}를 선택하고 응답의 {@code EXISTS}를 마지막 메일 번호로 기억한다. */
  private void selectInbox() {
    ImapResponse response = exchange(String.format(Locale.ROOT, SELECT_FORMAT, INBOX_MAILBOX));
    lastNumber = parseMailCount(response);
  }

  /** 마지막 메일을 읽고 응답의 UID를 기억한다. 메일이 없으면 안내만 한다. */
  private void fetchLastMail() {
    runOrSkip(
        lastNumber != 0,
        () -> {
          ImapResponse response =
              exchange(String.format(Locale.ROOT, FETCH_LAST_MAIL_FORMAT, lastNumber));
          lastUid = extractFirstGroup(response, UID_PATTERN);
        });
  }

  /** 응답에서 메일 개수를 읽는다. 읽을 수 없으면 0이다. */
  private int parseMailCount(ImapResponse response) {
    String count = extractFirstGroup(response, EXISTS_PATTERN);
    if (count == null) {
      return 0;
    }
    try {
      return Integer.parseInt(count);
    } catch (NumberFormatException exception) {
      return 0;
    }
  }

  /** 응답 줄 중 처음 맞는 줄에서 패턴의 첫 그룹을 돌려준다. 없으면 {@code null}이다. */
  private String extractFirstGroup(ImapResponse response, Pattern pattern) {
    for (String line : response.lines()) {
      Matcher matcher = pattern.matcher(line);
      if (matcher.find()) {
        return matcher.group(FIRST_GROUP);
      }
    }
    return null;
  }

  /** {@code LOGOUT}을 보내고 응답에 {@code * BYE}가 있으면 연결을 닫는다. */
  private void logout() {
    if (exchange(LOGOUT_COMMAND).serverClosing()) {
      closeConnection();
    }
  }

  private void runFreeInput(Scanner scanner) {
    requireConnection();
    while (isOpen() && scanner.hasNextLine()) {
      String line = scanner.nextLine().strip();
      if (isFreeInputDone(line)) {
        return;
      }
      if (exchange(line).serverClosing()) {
        closeConnection();
      }
    }
  }

  private boolean isFreeInputDone(String strippedLine) {
    return strippedLine.isEmpty() || strippedLine.equals(DemoConstant.FREE_INPUT_DONE);
  }

  private ImapResponse exchange(String commandText) {
    return ImapConsole.exchange(requireConnection(), commandText, printer);
  }

  private ImapConnection requireConnection() {
    if (connection == null) {
      throw new MailClientException(ClientErrorCode.CONNECTION_CLOSED);
    }
    return connection;
  }

  /** 연결을 닫고 비운다. */
  private void closeConnection() {
    ImapConnection closing = connection;
    connection = null;
    if (closing != null) {
      closing.close();
    }
  }
}
