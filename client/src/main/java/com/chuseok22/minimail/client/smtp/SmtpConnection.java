package com.chuseok22.minimail.client.smtp;

import com.chuseok22.minimail.client.common.ClientErrorCode;
import com.chuseok22.minimail.client.common.MailClientException;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * @author 송성조
 */
public class SmtpConnection implements AutoCloseable {

  private final Socket socket;
  private final BufferedReader reader;
  private final OutputStream outputStream;

  public SmtpConnection(String host, int port) {
    try {
      socket = new Socket(host, port);
      socket.setSoTimeout(SmtpClientConstant.READ_TIMEOUT_MILLISECONDS);
      reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
      outputStream = socket.getOutputStream();
    } catch (IOException exception) {
      throw new MailClientException(ClientErrorCode.SERVER_CONNECTION_FAILED);
    }
  }

  public void writeLine(String line) {
    try {
      outputStream.write((line + SmtpClientConstant.LINE_TERMINATOR).getBytes(StandardCharsets.UTF_8));
      outputStream.flush();
    } catch (IOException exception) {
      throw new MailClientException(ClientErrorCode.SERVER_CONNECTION_FAILED);
    }
  }

  /**
   * "250-..." 면 다음 줄까지 읽음
   */
  public SmtpClientReply readReply() {
    String line = readLine();
    while (line.length() > SmtpClientConstant.REPLY_CODE_LENGTH
      && line.charAt(SmtpClientConstant.REPLY_CODE_LENGTH) == SmtpClientConstant.CONTINUATION_MARK) {
      System.out.println("S: " + line);
      line = readLine();
    }
    System.out.println("S: " + line);
    return new SmtpClientReply(parseCode(line), line);
  }

  public SmtpClientReply command(String line, int expectedCode) {
    System.out.println("C: " + line);
    writeLine(line);
    return expect(expectedCode);
  }

  public SmtpClientReply expect(int expectedCode) {
    SmtpClientReply reply = readReply();
    if (reply.code() != expectedCode) {
      throw new MailClientException(ClientErrorCode.SMTP_UNEXPECTED_REPLY, reply.line());
    }
    return reply;
  }

  @Override
  public void close() {
    try {
      socket.close();
    } catch (IOException exception) {
      throw new MailClientException(ClientErrorCode.SERVER_CONNECTION_FAILED);
    }
  }

  private String readLine() {
    try {
      String line = reader.readLine();
      if (line == null) {
        throw new MailClientException(ClientErrorCode.SERVER_CONNECTION_FAILED);
      }
      return line;
    } catch (IOException exception) {
      throw new MailClientException(ClientErrorCode.SERVER_CONNECTION_FAILED);
    }
  }

  private int parseCode(String line) {
    try {
      return Integer.parseInt(line.substring(0, SmtpClientConstant.REPLY_CODE_LENGTH));
    } catch (RuntimeException exception) {
      throw new MailClientException(ClientErrorCode.SMTP_UNEXPECTED_REPLY, line);
    }
  }
}
