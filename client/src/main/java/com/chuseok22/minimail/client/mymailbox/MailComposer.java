package com.chuseok22.minimail.client.mymailbox;

import com.chuseok22.minimail.client.common.ExchangePrinter;
import com.chuseok22.minimail.client.common.MailClientException;
import com.chuseok22.minimail.client.common.SeedAccount;
import com.chuseok22.minimail.client.config.ClientConfig;
import com.chuseok22.minimail.client.imap.ImapConnection;
import com.chuseok22.minimail.client.smtp.SmtpClientConstant;
import com.chuseok22.minimail.client.smtp.SmtpMailSender;
import com.chuseok22.minimail.client.smtp.SmtpMessage;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

/**
 * 메일 쓰기. 받는 사람·제목·본문을 고르거나 입력받아 SMTP로 보내고, 보낸 메일의 사본을 IMAP {@code APPEND}로 Sent에 넣는다.
 * SMTP 실패는 여기서 안내하고 끝내므로 IMAP 연결에는 영향이 없다.
 *
 * @author 백지훈
 */
@RequiredArgsConstructor
public class MailComposer {

  private static final String LINE_TERMINATOR = "\r\n";

  private final ClientConfig config;
  private final ImapConnection imapConnection;
  private final ConsolePrompt prompt;
  private final ExchangePrinter printer;

  /** 메일 한 통을 써서 보낸다. 입력이 끝나면 보내지 않고 돌아간다. */
  public void compose(SeedAccount sender) {
    SeedAccount[] accounts = SeedAccount.values();
    for (int index = 0; index < accounts.length; index++) {
      printer.printNotice(
          String.format(
              Locale.ROOT, MyMailboxConstant.NUMBERED_ITEM_FORMAT, index + 1, accounts[index].getAddress()));
    }
    List<Integer> recipientNumbers =
        prompt.readNumberList(MyMailboxConstant.RECIPIENT_PROMPT, 1, accounts.length);
    if (recipientNumbers.isEmpty()) {
      return;
    }
    Optional<String> subject =
        prompt.readTextOrDefault(MyMailboxConstant.SUBJECT_PROMPT, MyMailboxConstant.DEFAULT_SUBJECT);
    if (subject.isEmpty()) {
      return;
    }
    Optional<String> body =
        prompt.readTextOrDefault(MyMailboxConstant.BODY_PROMPT, MyMailboxConstant.DEFAULT_BODY);
    if (body.isEmpty()) {
      return;
    }
    List<String> recipients =
        recipientNumbers.stream().map(number -> accounts[number - 1].getAddress()).toList();
    SmtpMessage message =
        new SmtpMessage(sender.getAddress(), recipients, subject.get(), List.of(body.get()));
    if (send(message)) {
      saveToSent(message);
    }
  }

  /**
   * 보낸 메일 사본 - 본문 줄의 dot-stuffing(맨 앞 "." 하나 더)을 되돌리고 줄마다 CRLF를 붙인다. {@code toDataLines()}가 날짜를
   * 새로 만들므로 사본의 {@code Date:}는 실제로 보낸 메일과 1초 정도 다를 수 있다.
   */
  static byte[] sentCopy(SmtpMessage message) {
    List<String> lines = new ArrayList<>();
    boolean inBody = false;
    for (String line : message.toDataLines()) {
      boolean stuffed = inBody && line.startsWith(SmtpClientConstant.DATA_END + SmtpClientConstant.DATA_END);
      lines.add(stuffed ? line.substring(1) : line);
      if (line.isEmpty()) {
        inBody = true;
      }
    }
    return (String.join(LINE_TERMINATOR, lines) + LINE_TERMINATOR).getBytes(StandardCharsets.UTF_8);
  }

  /** SMTP로 보낸다. 실패하면 안내하고 false를 돌려준다. */
  private boolean send(SmtpMessage message) {
    try {
      new SmtpMailSender(config.mailServerHost(), config.smtpPort()).send(message);
      return true;
    } catch (MailClientException exception) {
      printer.printNotice(MyMailboxConstant.FAILURE_PREFIX + exception.getMessage());
      return false;
    } finally {
      printer.endExchange();
    }
  }

  private void saveToSent(SmtpMessage message) {
    imapConnection.sendWithLiteral(
        MyMailboxConstant.APPEND_SENT_COMMAND,
        sentCopy(message),
        printer::printRequest,
        printer::printResponse);
    printer.endExchange();
  }
}
