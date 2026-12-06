package com.chuseok22.minimail.client.imap;

import com.chuseok22.minimail.client.common.ClientErrorCode;
import com.chuseok22.minimail.client.common.MailClientException;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * IMAP 서버와의 TCP 연결 하나. 명령을 보내고 그 명령의 태그 완료 줄까지 응답을 읽는다. 화면과 입력은 모른다.
 *
 * <pre>
 * C: a1 NOOP
 * S: a1 OK NOOP completed
 * </pre>
 *
 * 명령마다 태그({@code a1}, {@code a2}, ...)를 앞에 붙여 보내고, 서버가 같은 태그로 보내는 완료 줄이 올 때까지 읽는다.
 * 한 번에 명령 하나만 보낸다 ({@link #send} 다음에 {@link #readResponse}).
 */
public final class ImapConnection implements AutoCloseable {

  private static final int CONNECT_TIMEOUT_MILLISECONDS = 10_000;
  private static final int RESPONSE_TIMEOUT_MILLISECONDS = 30_000;
  private static final int MILLISECONDS_PER_SECOND = 1_000;
  private static final String TAG_PREFIX = "a";
  private static final String TAG_SEPARATOR = " ";
  private static final String LINE_TERMINATOR = "\r\n";

  private final Socket socket;
  private final BufferedReader reader;
  private final OutputStream writer;
  private int tagSequence;
  private String pendingTag;

  private ImapConnection(Socket socket) throws IOException {
    this.socket = socket;
    this.reader =
        new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
    this.writer = socket.getOutputStream();
  }

  /**
   * 서버에 접속한다.
   *
   * @throws MailClientException 접속하지 못했을 때 ({@code CONNECTION_FAILED})
   */
  public static ImapConnection open(String host, int port) {
    Socket socket = new Socket();
    try {
      socket.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MILLISECONDS);
      socket.setSoTimeout(RESPONSE_TIMEOUT_MILLISECONDS);
      return new ImapConnection(socket);
    } catch (IOException exception) {
      closeSocket(socket);
      throw new MailClientException(ClientErrorCode.CONNECTION_FAILED, host, port);
    }
  }

  /** 서버가 접속 직후 먼저 보내는 인사말 한 줄을 읽는다. */
  public String readGreeting() {
    return readOneLine();
  }

  /**
   * 명령 하나를 보낸다. 태그를 앞에 붙이고 줄 끝({@code \r\n})을 더해 보낸다.
   *
   * @return 실제로 보낸 줄 (태그 포함, 줄 끝 제외)
   */
  public String send(String commandText) {
    pendingTag = TAG_PREFIX + (++tagSequence);
    String requestLine = pendingTag + TAG_SEPARATOR + commandText;
    try {
      writer.write((requestLine + LINE_TERMINATOR).getBytes(StandardCharsets.UTF_8));
      writer.flush();
    } catch (IOException exception) {
      throw new MailClientException(ClientErrorCode.SERVER_CONNECTION_FAILED);
    }
    return requestLine;
  }

  /**
   * 마지막으로 보낸 명령의 태그 완료 줄까지 응답을 읽는다. 줄을 하나 읽을 때마다 바로 {@code lineHandler} 에 넘겨, 중간에
   * 연결이 끊기거나 시간이 초과돼도 그때까지 받은 줄은 이미 화면에 나와 있다.
   *
   * @throws MailClientException 연결이 닫히거나, 제한 시간이 지나거나, 완료 줄을 해석하지 못했을 때
   */
  public ImapResponse readResponse(Consumer<String> lineHandler) {
    String completionPrefix = pendingTag + TAG_SEPARATOR;
    List<String> lines = new ArrayList<>();
    while (true) {
      String line = readOneLine();
      lineHandler.accept(line);
      lines.add(line);
      if (line.startsWith(completionPrefix)) {
        return new ImapResponse(
            pendingTag, lines, parseStatus(line.substring(completionPrefix.length())));
      }
    }
  }

  /** 연결을 닫는다. 이미 닫혔으면 아무것도 하지 않는다. */
  @Override
  public void close() {
    closeSocket(socket);
  }

  /** 서버가 보낸 한 줄을 읽는다. EOF, 시간 초과, 입출력 오류를 클라이언트 오류로 바꾼다. */
  private String readOneLine() {
    try {
      String line = reader.readLine();
      if (line == null) {
        throw new MailClientException(ClientErrorCode.CONNECTION_CLOSED);
      }
      return line;
    } catch (SocketTimeoutException exception) {
      throw new MailClientException(
          ClientErrorCode.RESPONSE_TIMEOUT, RESPONSE_TIMEOUT_MILLISECONDS / MILLISECONDS_PER_SECOND);
    } catch (IOException exception) {
      throw new MailClientException(ClientErrorCode.SERVER_CONNECTION_FAILED);
    }
  }

  private static ImapCompletionStatus parseStatus(String textAfterTag) {
    String statusWord = textAfterTag.split(TAG_SEPARATOR, 2)[0];
    try {
      return ImapCompletionStatus.valueOf(statusWord);
    } catch (IllegalArgumentException exception) {
      throw new MailClientException(ClientErrorCode.IMAP_RESPONSE_INVALID);
    }
  }

  private static void closeSocket(Socket socket) {
    try {
      socket.close();
    } catch (IOException exception) {
      // 이미 닫혔거나 닫을 수 없는 소켓은 더 할 일이 없다
    }
  }
}
