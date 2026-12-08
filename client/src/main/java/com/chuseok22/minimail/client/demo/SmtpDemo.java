package com.chuseok22.minimail.client.demo;

import com.chuseok22.minimail.client.common.ClientErrorCode;
import com.chuseok22.minimail.client.common.ExchangePrinter;
import com.chuseok22.minimail.client.common.MailClientException;
import com.chuseok22.minimail.client.config.ClientConfig;
import com.chuseok22.minimail.client.smtp.SmtpClientConstant;
import com.chuseok22.minimail.client.smtp.SmtpClientReply;
import com.chuseok22.minimail.client.smtp.SmtpConnection;
import com.chuseok22.minimail.client.smtp.SmtpMessage;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;
import lombok.RequiredArgsConstructor;

/**
 * SMTP 시연 시나리오(14단계). sungjo가 koeun과 jihoon에게 메일 한 통을 보낸다.
 *
 * <p>연결은 첫 단계에서 열고 {@code QUIT} 단계 또는 통신 오류에서 닫는다. 오류 장면(없는 받는 사람)은 서버가 {@code
 * DATA} 뒤 상태를 처음으로 되돌리므로 {@code MAIL} 직후에 둔다.
 *
 * @author 백지훈
 */
@RequiredArgsConstructor
public class SmtpDemo implements DemoProtocol {

  private static final String PROTOCOL_NAME = "SMTP";

  private static final String MAIL_COMMAND = "MAIL";
  private static final String RCPT_COMMAND = "RCPT";
  private static final String EHLO_COMMAND = "EHLO";
  private static final String HELO_COMMAND = "HELO";
  private static final String NOOP_COMMAND = "NOOP";
  private static final String RSET_COMMAND = "RSET";
  private static final String DATA_COMMAND = "DATA";
  private static final String QUIT_COMMAND = "QUIT";

  private static final String MAIL_FROM_FORMAT = "MAIL FROM:<%s>";
  private static final String RCPT_TO_FORMAT = "RCPT TO:<%s>";
  private static final String GREETING_FORMAT = "%s %s";

  private final ClientConfig config;
  private final ExchangePrinter printer;

  /** 열려 있는 연결. 첫 단계 전과 닫힌 뒤에는 {@code null}이다. */
  private SmtpConnection connection;

  @Override
  public String name() {
    return PROTOCOL_NAME;
  }

  @Override
  public List<DemoStep> steps() {
    return List.of(
        guardedStep("CONNECT", "서버에 TCP로 접속하고 인사말(220)을 받는다", "접속 전 → 접속됨", this::connect),
        lineStep(
            EHLO_COMMAND,
            "클라이언트를 소개하고 서버 확장 목록을 받는다",
            "접속됨 → 인사 완료",
            greetingLine(EHLO_COMMAND),
            SmtpClientConstant.OK),
        lineStep(
            HELO_COMMAND,
            "구형 인사도 받아 준다",
            "인사 완료 유지",
            greetingLine(HELO_COMMAND),
            SmtpClientConstant.OK),
        lineStep(
            NOOP_COMMAND,
            "아무 일도 하지 않고 연결만 확인한다",
            "상태 변화 없음",
            NOOP_COMMAND,
            SmtpClientConstant.OK),
        mailFromStep(),
        lineStep(
            RCPT_COMMAND,
            "없는 받는 사람은 거절된다(의도한 오류, 550)",
            "MAIL 유지",
            recipientLine(DemoConstant.UNKNOWN_ADDRESS),
            DemoConstant.MAILBOX_UNAVAILABLE_CODE),
        recipientStep(DemoConstant.POP3_ADDRESS, "받는 사람 koeun을 더한다", "MAIL → RCPT"),
        recipientStep(DemoConstant.IMAP_ADDRESS, "받는 사람 jihoon을 더한다", "RCPT 유지"),
        lineStep(
            RSET_COMMAND,
            "지금까지의 봉투를 취소한다",
            "RCPT → 인사 완료",
            RSET_COMMAND,
            SmtpClientConstant.OK),
        mailFromStep(),
        recipientStep(DemoConstant.POP3_ADDRESS, "받는 사람 koeun을 다시 더한다", "MAIL → RCPT"),
        recipientStep(DemoConstant.IMAP_ADDRESS, "받는 사람 jihoon을 다시 더한다", "RCPT 유지"),
        guardedStep(
            DATA_COMMAND,
            "헤더와 본문을 보내고 . 한 줄로 끝낸다",
            "RCPT → DATA → 인사 완료(메일 저장)",
            this::sendData),
        guardedStep(QUIT_COMMAND, "연결을 끝낸다", "인사 완료 → 종료", this::quit));
  }

  @Override
  public boolean isOpen() {
    return connection != null;
  }

  /**
   * 직접 입력 모드. 빈 줄이나 {@code done}이면 돌아오고, {@code DATA} 뒤에는 {@code .} 한 줄이 올 때까지 빈 줄과
   * {@code done}도 본문으로 보낸다. 오류가 나면 안내하고 연결을 닫는다.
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

  /** {@code QUIT}을 보내 응답을 읽고 닫는다. 이미 끊긴 연결의 실패는 무시한다. */
  @Override
  public void closeForQuit() {
    if (!isOpen()) {
      return;
    }
    try {
      connection.command(QUIT_COMMAND, SmtpClientConstant.CLOSING);
    } catch (MailClientException ignored) {
      // 종료 정리는 최선 노력이다. QUIT이 실패해도 연결은 닫는다.
    } finally {
      closeConnection();
    }
  }

  private DemoStep guardedStep(
      String command, String description, String stateChange, Runnable action) {
    return new DemoStep(command, description, stateChange, () -> runGuarded(action));
  }

  /** 한 줄을 보내고 기대한 응답 코드를 확인하는 단계. */
  private DemoStep lineStep(
      String command, String description, String stateChange, String line, int expectedCode) {
    return guardedStep(
        command, description, stateChange, () -> requireConnection().command(line, expectedCode));
  }

  private DemoStep mailFromStep() {
    return lineStep(
        MAIL_COMMAND,
        "보내는 사람 sungjo를 지정한다",
        "인사 완료 → MAIL",
        String.format(Locale.ROOT, MAIL_FROM_FORMAT, DemoConstant.SENDER_ADDRESS),
        SmtpClientConstant.OK);
  }

  private DemoStep recipientStep(String address, String description, String stateChange) {
    return lineStep(
        RCPT_COMMAND, description, stateChange, recipientLine(address), SmtpClientConstant.OK);
  }

  private String recipientLine(String address) {
    return String.format(Locale.ROOT, RCPT_TO_FORMAT, address);
  }

  private String greetingLine(String greetingCommand) {
    return String.format(
        Locale.ROOT, GREETING_FORMAT, greetingCommand, SmtpClientConstant.CLIENT_NAME);
  }

  /**
   * 단계 동작을 실행한다. 서버의 응답 거절({@code SMTP_UNEXPECTED_REPLY})이 아닌 통신 오류면 연결을 닫고 다시 던져
   * 실행기가 남은 단계를 건너뛰게 한다.
   */
  private void runGuarded(Runnable action) {
    try {
      action.run();
    } catch (MailClientException exception) {
      if (exception.getErrorCode() != ClientErrorCode.SMTP_UNEXPECTED_REPLY) {
        closeConnection();
      }
      throw exception;
    }
  }

  /** 접속하고 인사말을 확인한다. 인사말이 틀리면 쓸 수 없는 연결이므로 닫는다. */
  private void connect() {
    connection = new SmtpConnection(config.mailServerHost(), config.smtpPort());
    try {
      connection.expect(SmtpClientConstant.SERVICE_READY);
    } catch (MailClientException exception) {
      closeConnection();
      throw exception;
    }
  }

  /** {@code DATA}를 보내고 헤더와 본문 줄을 {@code C:}로 보이며 전송한 뒤 {@code .}로 끝낸다. */
  private void sendData() {
    SmtpConnection openConnection = requireConnection();
    openConnection.command(DATA_COMMAND, SmtpClientConstant.START_MAIL_INPUT);
    SmtpMessage message =
        new SmtpMessage(
            DemoConstant.SENDER_ADDRESS,
            List.of(DemoConstant.POP3_ADDRESS, DemoConstant.IMAP_ADDRESS),
            DemoConstant.MAIL_SUBJECT,
            DemoConstant.MAIL_BODY_LINES);
    for (String line : message.toDataLines()) {
      printer.printRequest(line);
      openConnection.writeLine(line);
    }
    openConnection.command(SmtpClientConstant.DATA_END, SmtpClientConstant.OK);
  }

  private void quit() {
    requireConnection().command(QUIT_COMMAND, SmtpClientConstant.CLOSING);
    closeConnection();
  }

  private void runFreeInput(Scanner scanner) {
    SmtpConnection openConnection = requireConnection();
    boolean bodyMode = false;
    while (isOpen()) {
      if (!scanner.hasNextLine()) {
        if (bodyMode) {
          closeConnection();
        }
        return;
      }
      String line = scanner.nextLine();
      if (bodyMode) {
        bodyMode = !sendBodyLine(openConnection, line);
      } else if (isFreeInputDone(line)) {
        return;
      } else {
        bodyMode = sendCommandLine(openConnection, line);
      }
    }
  }

  private boolean isFreeInputDone(String line) {
    String stripped = line.strip();
    return stripped.isEmpty() || stripped.equals(DemoConstant.FREE_INPUT_DONE);
  }

  /** 명령 줄을 보내고 응답을 읽는다. 본문 입력을 시작해도 되는 응답(354)이면 true, 종료 응답(221)이면 연결을 닫는다. */
  private boolean sendCommandLine(SmtpConnection openConnection, String line) {
    printer.printRequest(line);
    openConnection.writeLine(line);
    SmtpClientReply reply = openConnection.readReply();
    if (reply.code() == SmtpClientConstant.CLOSING) {
      closeConnection();
    }
    return reply.code() == SmtpClientConstant.START_MAIL_INPUT;
  }

  /** 본문 줄을 원문 그대로 보낸다. 본문이 끝나는 {@code .} 줄이면 응답을 읽고 true를 돌려준다. */
  private boolean sendBodyLine(SmtpConnection openConnection, String line) {
    printer.printRequest(line);
    openConnection.writeLine(line);
    if (!line.equals(SmtpClientConstant.DATA_END)) {
      return false;
    }
    openConnection.readReply();
    return true;
  }

  private SmtpConnection requireConnection() {
    if (connection == null) {
      throw new MailClientException(ClientErrorCode.CONNECTION_CLOSED);
    }
    return connection;
  }

  /** 연결을 닫고 비운다. 닫기 실패는 이미 끊긴 연결이므로 무시한다. */
  private void closeConnection() {
    SmtpConnection closing = connection;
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
