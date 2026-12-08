package com.chuseok22.minimail.client.demo;

import com.chuseok22.minimail.client.common.ClientErrorCode;
import com.chuseok22.minimail.client.common.ExchangePrinter;
import com.chuseok22.minimail.client.common.MailClientException;
import com.chuseok22.minimail.client.config.ClientConfig;
import com.chuseok22.minimail.client.pop3.Pop3Connection;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;
import lombok.RequiredArgsConstructor;

/**
 * POP3 시연 시나리오(13단계). koeun이 받은 메일을 확인하고 삭제 표시와 취소를 해 본 뒤 {@code QUIT}으로 끝낸다.
 *
 * <p>삭제는 {@code QUIT}에서만 반영된다. 그래서 {@code q}로 시연을 끝낼 때는 {@code QUIT}을 보내지 않고 소켓만 닫는다.
 *
 * @author 백지훈
 */
@RequiredArgsConstructor
public class Pop3Demo implements DemoProtocol {

  private static final String PROTOCOL_NAME = "POP3";

  private static final String USER_COMMAND = "USER";
  private static final String PASS_COMMAND = "PASS";
  private static final String STAT_COMMAND = "STAT";
  private static final String LIST_COMMAND = "LIST";
  private static final String UIDL_COMMAND = "UIDL";
  private static final String RETR_COMMAND = "RETR";
  private static final String DELE_COMMAND = "DELE";
  private static final String RSET_COMMAND = "RSET";
  private static final String NOOP_COMMAND = "NOOP";
  private static final String QUIT_COMMAND = "QUIT";

  private static final String ARGUMENT_FORMAT = "%s %s";
  private static final String WHITESPACE_PATTERN = "\\s+";

  /** {@code STAT} 응답({@code +OK <개수> <옥텟>})에서 메일 개수가 있는 위치. */
  private static final int STAT_COUNT_INDEX = 1;

  /** 마지막 메일 번호에 더해 존재하지 않는 번호를 만드는 값(오류 장면용). */
  private static final int NONEXISTENT_NUMBER_OFFSET = 1000;

  private final ClientConfig config;
  private final ExchangePrinter printer;

  /** 열려 있는 연결. 첫 단계 전과 닫힌 뒤에는 {@code null}이다. */
  private Pop3Connection connection;

  /** {@code STAT}로 알아낸 메일 개수이자 마지막 메일 번호. 메일이 없거나 알 수 없으면 0이다. */
  private int lastNumber;

  @Override
  public String name() {
    return PROTOCOL_NAME;
  }

  @Override
  public List<DemoStep> steps() {
    return List.of(
        guardedStep(
            "CONNECT", "서버에 TCP로 접속하고 인사말(+OK)을 받는다", "접속 전 → AUTHORIZATION", this::connect),
        lineStep(
            USER_COMMAND,
            "사용자 이름 koeun을 알린다",
            "AUTHORIZATION 유지",
            argumentLine(USER_COMMAND, DemoConstant.POP3_ADDRESS)),
        lineStep(
            PASS_COMMAND,
            "비밀번호로 로그인한다",
            "AUTHORIZATION → TRANSACTION",
            argumentLine(PASS_COMMAND, DemoConstant.POP3_PASSWORD)),
        guardedStep(STAT_COMMAND, "메일 개수와 총 크기를 묻는다", "TRANSACTION 유지", this::stat),
        multiLineStep(LIST_COMMAND, "메일 번호와 크기 목록을 받는다", "TRANSACTION 유지", LIST_COMMAND),
        multiLineStep(UIDL_COMMAND, "메일마다 바뀌지 않는 고유 식별자를 받는다", "TRANSACTION 유지", UIDL_COMMAND),
        guardedStep(
            RETR_COMMAND,
            "마지막 메일 본문을 읽는다",
            "TRANSACTION 유지",
            this::retrieveLastMail),
        deleteStep("마지막 메일에 삭제 표시를 한다", "TRANSACTION 유지(삭제 표시만)"),
        lineStep(RSET_COMMAND, "삭제 표시를 모두 취소한다", "TRANSACTION 유지(표시 취소)", RSET_COMMAND),
        lineStep(NOOP_COMMAND, "아무 일도 하지 않고 연결만 확인한다", "상태 변화 없음", NOOP_COMMAND),
        deleteStep("마지막 메일에 삭제 표시를 다시 한다", "TRANSACTION 유지(삭제 표시만)"),
        guardedStep(
            RETR_COMMAND,
            "없는 번호는 거절된다(의도한 오류, -ERR)",
            "TRANSACTION 유지",
            this::retrieveNonexistentMail),
        guardedStep(
            QUIT_COMMAND, "연결을 끝내고 삭제 표시한 메일을 지운다", "TRANSACTION → UPDATE → 종료", this::quit));
  }

  @Override
  public boolean isOpen() {
    return connection != null;
  }

  /**
   * 직접 입력 모드. 빈 줄이나 {@code done}이면 돌아온다. 서버가 -ERR로 거절하면 안내하고 이어 가며, 통신 오류면 안내하고
   * 연결을 닫는다. {@code QUIT}을 보내면 연결을 닫고 돌아온다.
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

  /** {@code QUIT}을 보내지 않고 소켓만 닫는다. {@code QUIT}을 보내면 삭제 표시가 반영되기 때문이다. */
  @Override
  public void closeForQuit() {
    closeConnection();
  }

  private DemoStep guardedStep(
      String command, String description, String stateChange, Runnable action) {
    return new DemoStep(command, description, stateChange, () -> runGuarded(action));
  }

  /** 한 줄을 보내고 {@code +OK} 한 줄을 받는 단계. */
  private DemoStep lineStep(String command, String description, String stateChange, String line) {
    return guardedStep(
        command, description, stateChange, () -> requireConnection().command(line));
  }

  /** 한 줄을 보내고 {@code .} 한 줄이 올 때까지 읽는 단계. */
  private DemoStep multiLineStep(
      String command, String description, String stateChange, String line) {
    return guardedStep(
        command, description, stateChange, () -> requireConnection().multiLineCommand(line));
  }

  private DemoStep deleteStep(String description, String stateChange) {
    return guardedStep(
        DELE_COMMAND,
        description,
        stateChange,
        () -> runForLastMail(() -> requireConnection().command(lastMailLine(DELE_COMMAND))));
  }

  private String argumentLine(String command, String argument) {
    return String.format(Locale.ROOT, ARGUMENT_FORMAT, command, argument);
  }

  private String lastMailLine(String command) {
    return argumentLine(command, String.valueOf(lastNumber));
  }

  /**
   * 단계 동작을 실행한다. 서버의 -ERR 응답({@code POP3_ERROR_REPLY})이 아닌 통신 오류면 연결을 닫고 다시 던져 실행기가 남은
   * 단계를 건너뛰게 한다.
   */
  private void runGuarded(Runnable action) {
    try {
      action.run();
    } catch (MailClientException exception) {
      if (exception.getErrorCode() != ClientErrorCode.POP3_ERROR_REPLY) {
        closeConnection();
      }
      throw exception;
    }
  }

  /** 접속하고 인사말을 확인한다. 인사말이 틀리면 쓸 수 없는 연결이므로 닫는다. */
  private void connect() {
    lastNumber = 0;
    connection = new Pop3Connection(config.mailServerHost(), config.pop3Port());
    try {
      connection.expectOk();
    } catch (MailClientException exception) {
      closeConnection();
      throw exception;
    }
  }

  /** {@code STAT} 응답에서 메일 개수를 읽어 마지막 메일 번호로 기억한다. */
  private void stat() {
    String reply = requireConnection().command(STAT_COMMAND);
    lastNumber = parseMailCount(reply);
  }

  /** 응답에서 메일 개수를 읽는다. 읽을 수 없거나 음수면 0이다. */
  private int parseMailCount(String reply) {
    String[] words = reply.strip().split(WHITESPACE_PATTERN);
    if (words.length <= STAT_COUNT_INDEX) {
      return 0;
    }
    try {
      return Math.max(0, Integer.parseInt(words[STAT_COUNT_INDEX]));
    } catch (NumberFormatException exception) {
      return 0;
    }
  }

  /** 마지막 메일 번호가 필요한 동작을 실행한다. 메일이 없으면 안내만 하고 건너뛴다. */
  private void runForLastMail(Runnable action) {
    if (lastNumber == 0) {
      printer.printNotice(DemoConstant.NO_MAIL_NOTICE);
      return;
    }
    action.run();
  }

  private void retrieveLastMail() {
    runForLastMail(() -> requireConnection().multiLineCommand(lastMailLine(RETR_COMMAND)));
  }

  /** 없는 번호를 읽어 -ERR을 받는 오류 장면. -ERR이 아닌 오류는 그대로 던진다. */
  private void retrieveNonexistentMail() {
    int nonexistentNumber = lastNumber + NONEXISTENT_NUMBER_OFFSET;
    String line = argumentLine(RETR_COMMAND, String.valueOf(nonexistentNumber));
    try {
      requireConnection().multiLineCommand(line);
    } catch (MailClientException exception) {
      if (exception.getErrorCode() != ClientErrorCode.POP3_ERROR_REPLY) {
        throw exception;
      }
      printer.printNotice(DemoConstant.INTENDED_ERROR_NOTICE);
    }
  }

  /** {@code QUIT}을 보내 삭제 표시를 반영시키고 연결을 닫는다. */
  private void quit() {
    requireConnection().command(QUIT_COMMAND);
    closeConnection();
  }

  private void runFreeInput(Scanner scanner) {
    Pop3Connection openConnection = requireConnection();
    while (isOpen() && scanner.hasNextLine()) {
      String line = scanner.nextLine();
      if (isFreeInputDone(line)) {
        return;
      }
      sendFreeInputLine(openConnection, line.strip());
    }
  }

  private boolean isFreeInputDone(String line) {
    String stripped = line.strip();
    return stripped.isEmpty() || stripped.equals(DemoConstant.FREE_INPUT_DONE);
  }

  /** 입력 한 줄을 보낸다. -ERR 응답은 안내하고 이어 가며, 통신 오류는 호출한 쪽으로 올린다. */
  private void sendFreeInputLine(Pop3Connection openConnection, String line) {
    String[] words = line.split(WHITESPACE_PATTERN);
    String commandWord = words[0].toUpperCase(Locale.ROOT);
    try {
      if (isMultiLineCommand(commandWord, words.length)) {
        openConnection.multiLineCommand(line);
      } else {
        openConnection.command(line);
      }
    } catch (MailClientException exception) {
      if (exception.getErrorCode() != ClientErrorCode.POP3_ERROR_REPLY) {
        throw exception;
      }
      printer.printNotice(DemoConstant.FAILURE_PREFIX + exception.getMessage());
      return;
    }
    if (commandWord.equals(QUIT_COMMAND)) {
      closeConnection();
    }
  }

  /** 응답이 여러 줄인 명령인지 판단한다. {@code RETR}과 인자 없는 {@code LIST}/{@code UIDL}이다. */
  private boolean isMultiLineCommand(String commandWord, int wordCount) {
    if (commandWord.equals(RETR_COMMAND)) {
      return true;
    }
    boolean listing = commandWord.equals(LIST_COMMAND) || commandWord.equals(UIDL_COMMAND);
    return listing && wordCount == 1;
  }

  private Pop3Connection requireConnection() {
    if (connection == null) {
      throw new MailClientException(ClientErrorCode.CONNECTION_CLOSED);
    }
    return connection;
  }

  /** 연결을 닫고 비운다. 닫기 실패는 이미 끊긴 연결이므로 무시한다. */
  private void closeConnection() {
    Pop3Connection closing = connection;
    connection = null;
    if (closing == null) {
      return;
    }
    try {
      closing.close();
    } catch (MailClientException ignored) {
      // 이미 끊긴 소켓이다. 연결 객체는 비웠으므로 더 할 일이 없다.
    }
  }
}
