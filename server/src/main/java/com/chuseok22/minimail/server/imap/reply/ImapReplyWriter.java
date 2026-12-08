package com.chuseok22.minimail.server.imap.reply;

import com.chuseok22.minimail.server.imap.ImapConstant;
import com.chuseok22.minimail.server.imap.command.ImapCommand;
import com.chuseok22.minimail.server.network.Session;
import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;

/**
 * @author 백지훈
 */
@UtilityClass
public class ImapReplyWriter {

  /**
   * 태그 없는 응답 전송 - 서버가 알려주는 정보
   * {@code * CAPABILITY IMAP4rev1}
   */
  public void untagged(Session session, String text) {
    session.writeLine(ImapConstant.IMAP_UNTAGGED + " " + text);
  }

  /**
   * 태그 있는 응답 전송 - 그 태그 명령의 최종 결과
   * {@code A1 BAD ...}
   */
  public void tagged(Session session, String tag, ImapReplyStatus status, String text) {
    session.writeLine(tag + " " + status.name() + " " + text);
  }

  /**
   * 명령 성공을 알리는 태그 있는 OK 응답
   * {@code A1 OK LIST completed}
   */
  public void completed(Session session, ImapCommand command) {
    tagged(session, command.tag(), ImapReplyStatus.OK, command.commandType().name() + " completed");
  }

  /**
   * 명령 성공을 알리는 태그 있는 OK 응답에 응답 코드를 붙여 전송
   * {@code A1 OK [READ-WRITE] SELECT completed}
   */
  public void completed(Session session, ImapCommand command, String responseCode) {
    tagged(session, command.tag(), ImapReplyStatus.OK, "[" + responseCode + "] " + command.commandType().name() + " completed");
  }

  /**
   * 플래그 목록 문자열 만들기 - 설정된 플래그만 나열하고 하나도 없으면 빈 괄호
   * ex) (\Seen \Deleted) / ()
   */
  public String flagList(boolean seen, boolean deleted) {
    List<String> flags = new ArrayList<>();
    if (seen) {
      flags.add(ImapConstant.IMAP_FLAG_SEEN);
    }
    if (deleted) {
      flags.add(ImapConstant.IMAP_FLAG_DELETED);
    }
    return "(" + String.join(" ", flags) + ")";
  }

  /**
   * 메일함의 메시지 수 응답 전송
   * {@code * 3 EXISTS}
   */
  public void exists(Session session, int count) {
    untagged(session, count + " EXISTS");
  }

  /**
   * 메일함의 \Recent 메시지 수 응답 전송
   * {@code * 0 RECENT}
   */
  public void recent(Session session, int count) {
    untagged(session, count + " RECENT");
  }

  /**
   * 응답 코드가 붙은 태그 없는 OK 응답 전송
   * {@code * OK [UIDNEXT 4] Predicted next UID}
   */
  public void okWithCode(Session session, String responseCode, String text) {
    untagged(session, "OK [" + responseCode + "] " + text);
  }

  /**
   * 메일이 지워졌음을 알리는 응답 전송 - 그 번호 뒤의 메일 번호는 하나씩 당겨짐
   * {@code * 4 EXPUNGE}
   */
  public void expunge(Session session, int messageNumber) {
    untagged(session, messageNumber + " EXPUNGE");
  }

  /**
   * STATUS 응답 전송 - 요청한 항목별 값
   * {@code * STATUS "INBOX" (MESSAGES 3 UIDNEXT 4)}
   */
  public void status(Session session, String mailboxName, String statusValues) {
    untagged(session, "STATUS " + quoted(mailboxName) + " (" + statusValues + ")");
  }

  /**
   * FETCH 응답 한 줄 전송 - 메시지 번호 하나의 요청한 항목별 값
   * {@code * 1 FETCH (FLAGS (\Seen) UID 1)}
   */
  public void fetch(Session session, int messageNumber, String fetchValues) {
    untagged(session, messageNumber + " FETCH (" + fetchValues + ")");
  }

  /**
   * literal 이 붙은 FETCH 응답 전송 - 일반 항목 뒤에 literal 을 차례로 붙임
   * 1. 첫 줄: * n FETCH (일반 항목 이름 {바이트수}
   * 2. literal 내용을 줄마다 전송 (내용이 CRLF 로 끝나므로 보낸 바이트 합 = {바이트수})
   * 3. 다음 literal 은 " 이름 {바이트수}" 줄로 시작, 끝에 ")" 한 줄
   * {@code * 1 FETCH (FLAGS (\Seen) BODY[] {25}}
   */
  public void fetchWithLiterals(Session session, int messageNumber, String fetchValues, List<ImapLiteral> literals) {
    String prefix = ImapConstant.IMAP_UNTAGGED + " " + messageNumber + " FETCH (" + (fetchValues.isEmpty() ? "" : fetchValues + " ");
    for (ImapLiteral literal : literals) {
      session.writeLine(prefix + literal.name() + " {" + literal.content().length + "}");
      literal.lines().forEach(session::writeLine);
      prefix = " ";
    }
    session.writeLine(")");
  }

  /**
   * literal 을 받을 준비가 됐음을 알리는 계속 응답 전송
   * {@code + Ready for literal data}
   */
  public void continuation(Session session, String text) {
    session.writeLine(ImapConstant.IMAP_CONTINUATION + " " + text);
  }

  /**
   * LIST 응답 한 줄 전송 - 메일함 이름에는 계층이 없으므로 구분자는 NIL
   * {@code * LIST (\Noinferiors) NIL "INBOX"}
   */
  public void list(Session session, String attributes, String mailboxName) {
    untagged(session, "LIST (" + attributes + ") " + ImapConstant.IMAP_NIL + " " + quoted(mailboxName));
  }

  /**
   * 문자열을 IMAP quoted string 으로 만든다. 큰따옴표와 역슬래시는 앞에 역슬래시를 붙인다
   * ex) Sent -> "Sent"
   */
  public String quoted(String value) {
    return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
  }
}
