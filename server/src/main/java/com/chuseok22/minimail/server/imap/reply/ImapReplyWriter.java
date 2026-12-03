package com.chuseok22.minimail.server.imap.reply;

import com.chuseok22.minimail.server.imap.ImapConstant;
import com.chuseok22.minimail.server.imap.command.ImapCommand;
import com.chuseok22.minimail.server.network.Session;
import lombok.experimental.UtilityClass;

@UtilityClass
public class ImapReplyWriter {

  /**
   * 태그 없는 응답 전송 - 서버가 알려주는 정보
   * {@code * CAPABILITY IMAP4rev1}
   */
  public static void untagged(Session session, String text) {
    session.writeLine(ImapConstant.IMAP_UNTAGGED + " " + text);
  }

  /**
   * 태그 있는 응답 전송 - 그 태그 명령의 최종 결과
   * {@code A1 BAD ...}
   */
  public static void tagged(Session session, String tag, ImapReplyStatus status, String text) {
    session.writeLine(tag + " " + status.name() + " " + text);
  }

  /**
   * 명령 성공을 알리는 태그 있는 OK 응답
   * {@code A1 OK LIST completed}
   */
  public static void completed(Session session, ImapCommand command) {
    tagged(session, command.tag(), ImapReplyStatus.OK, command.commandType().name() + " completed");
  }

  /**
   * LIST 응답 한 줄 전송 - 메일함 이름에는 계층이 없으므로 구분자는 NIL
   * {@code * LIST (\Noinferiors) NIL "INBOX"}
   */
  public static void list(Session session, String attributes, String mailboxName) {
    untagged(session, "LIST (" + attributes + ") " + ImapConstant.IMAP_NIL + " " + quoted(mailboxName));
  }

  /**
   * 문자열을 IMAP quoted string 으로 만든다. 큰따옴표와 역슬래시는 앞에 역슬래시를 붙인다
   * ex) Sent -> "Sent"
   */
  public static String quoted(String value) {
    return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
  }
}
