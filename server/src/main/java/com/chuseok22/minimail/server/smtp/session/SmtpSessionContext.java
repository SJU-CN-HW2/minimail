package com.chuseok22.minimail.server.smtp.session;

import com.chuseok22.minimail.server.member.Member;
import com.chuseok22.minimail.server.smtp.SmtpConstant;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import lombok.Getter;

/**
 * 연결 하나의 SMTP 상태
 *
 * @author 송성조
 */
@Getter
public class SmtpSessionContext {

  private SmtpState state = SmtpState.CONNECTED;
  private String clientName;
  private String reversePath;
  private final List<Member> recipients = new ArrayList<>();
  private final ByteArrayOutputStream messageBuffer = new ByteArrayOutputStream();
  private boolean messageTooLarge;

  /**
   * 진행 중이던 메일은 버림
   */
  public void greet(String clientName) {
    this.clientName = clientName;
    reset();
  }

  public void startMail(String reversePath) {
    this.reversePath = reversePath;
    state = SmtpState.MAIL_FROM;
  }

  public void addRecipient(Member recipient) {
    recipients.add(recipient);
    state = SmtpState.RCPT_TO;
  }

  public void startData() {
    messageBuffer.reset();
    messageTooLarge = false;
    state = SmtpState.DATA;
  }

  /**
   * 크기 초과면 버리고 표시만 남김
   */
  public void appendLine(String line) {
    byte[] bytes = (line + SmtpConstant.LINE_TERMINATOR).getBytes(StandardCharsets.UTF_8);
    if (messageTooLarge || messageBuffer.size() + bytes.length > SmtpConstant.MAXIMUM_MESSAGE_BYTES) {
      messageTooLarge = true;
      messageBuffer.reset();
      return;
    }
    messageBuffer.writeBytes(bytes);
  }

  public byte[] getMessage() {
    return messageBuffer.toByteArray();
  }

  public void reset() {
    reversePath = null;
    recipients.clear();
    messageBuffer.reset();
    messageTooLarge = false;
    state = clientName == null ? SmtpState.CONNECTED : SmtpState.GREETED;
  }

  public boolean isState(SmtpState... expectedStates) {
    return Arrays.asList(expectedStates).contains(state);
  }
}
