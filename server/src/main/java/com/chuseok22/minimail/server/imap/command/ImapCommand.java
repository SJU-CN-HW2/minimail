package com.chuseok22.minimail.server.imap.command;

import com.chuseok22.minimail.server.common.MailServerException;
import com.chuseok22.minimail.server.common.ServerErrorCode;
import java.util.List;
import lombok.extern.slf4j.Slf4j;

/**
 * @author 백지훈
 */
@Slf4j
public record ImapCommand(
  String tag,
  ImapCommandType commandType,
  List<String> arguments
) {

  /**
   * arguments 개수 검증 - BAD 응답
   */
  public void requireArgumentCount(int expectedCount) {
    if (arguments().size() != expectedCount) {
      log.warn("[IMAP]: ImapCommand arguments 개수가 일치하지 않습니다 - 요청 argument 개수: {}, 기대 argument 개수: {}", arguments().size(), expectedCount);
      throw new MailServerException(ServerErrorCode.IMAP_INVALID_SYNTAX);
    }
  }
}
