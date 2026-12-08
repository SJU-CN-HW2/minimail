package com.chuseok22.minimail.client.pop3;

import com.chuseok22.minimail.client.common.ClientErrorCode;
import com.chuseok22.minimail.client.common.MailClientException;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * POP3 서버와 연결 하나
 * 보내는 줄은 "C: ", 받은 줄은 "S: "를 붙여 화면에 출력
 *
 * @author 백지훈
 * @author 이고은
 */
public class Pop3Connection implements AutoCloseable {

  private static final int READ_TIMEOUT_MILLISECONDS = 30_000;
  private static final String OK = "+OK";
  private static final String TERMINATION = ".";
  private static final String LINE_TERMINATOR = "\r\n";

  private final Socket socket;
  private final BufferedReader reader;
  private final OutputStream outputStream;

  public Pop3Connection(String host, int port) {
    try {
      socket = new Socket(host, port);
      socket.setSoTimeout(READ_TIMEOUT_MILLISECONDS);
      reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
      outputStream = socket.getOutputStream();
    } catch (IOException exception) {
      throw new MailClientException(ClientErrorCode.POP3_CONNECTION_FAILED);
    }
  }

  /**
   * 한 줄 응답 명령 (USER, PASS, STAT, DELE, RSET, QUIT)
   * C: DELE 1
   * S: +OK message 1 deleted
   */
  public String command(String line) {
    System.out.println("C: " + line);
    writeLine(line);
    return expectOk();
  }

  /**
   * 여러 줄 응답 명령 (LIST, RETR, UIDL), "." 줄까지 읽음
   * C: LIST
   * S: +OK 2 messages
   * S: 1 100
   * S: 2 80
   * S: .
   */
  public void multiLineCommand(String line) {
    command(line);
    String received = readLine();
    while (!received.equals(TERMINATION)) {
      received = readLine();
    }
  }

  /**
   * 응답 첫 줄이 +OK인지 확인, 아니면 예외
   * 접속 직후 인사말 확인에도 씀
   * S: +OK minimail POP3 ready
   */
  public String expectOk() {
      String line = readLine();
      if (!line.startsWith(OK)) {
          throw new MailClientException(ClientErrorCode.POP3_ERROR_REPLY, line);
      }
      return line;
  }

  @Override
  public void close() {
    try {
      socket.close();
    } catch (IOException exception) {
      throw new MailClientException(ClientErrorCode.POP3_CONNECTION_FAILED);
    }
  }

  private void writeLine(String line) {
    try {
      outputStream.write((line + LINE_TERMINATOR).getBytes(StandardCharsets.UTF_8));
      outputStream.flush();
    } catch (IOException exception) {
      throw new MailClientException(ClientErrorCode.POP3_CONNECTION_FAILED);
    }
  }

  private String readLine() {
    try {
      String line = reader.readLine();
      if (line == null) {
        throw new MailClientException(ClientErrorCode.POP3_CONNECTION_FAILED);
      }
      System.out.println("S: " + line);
      return line;
    } catch (IOException exception) {
      throw new MailClientException(ClientErrorCode.POP3_CONNECTION_FAILED);
    }
  }
}
