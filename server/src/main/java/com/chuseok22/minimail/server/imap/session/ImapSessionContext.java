package com.chuseok22.minimail.server.imap.session;

import com.chuseok22.minimail.server.common.MailServerException;
import com.chuseok22.minimail.server.common.ServerErrorCode;
import com.chuseok22.minimail.server.member.Member;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

/**
 * IMAP 연결 하나의 상태
 */
@Getter
@Slf4j
public class ImapSessionContext {

  private ImapSessionState imapSessionState = ImapSessionState.NOT_AUTHENTICATED;
  private Member member;

  /**
   * 로그인 성공 시
   */
  public void authenticate(Member member) {
    this.member = member;
    imapSessionState = ImapSessionState.AUTHENTICATED;
  }

  /**
   * 로그아웃
   */
  public void logout() {
    this.member = null;
    this.imapSessionState = ImapSessionState.LOGOUT;
  }

  /**
   * IMAP 세션 기대 상태 검증
   */
  public void requireState(ImapSessionState expectedState) {
    if (imapSessionState != expectedState) {
      log.warn("IMAP 세션 상태가 올바르지 않습니다. 현재상태: {}, 기대한 상태: {}", imapSessionState, expectedState);
      throw new MailServerException(ServerErrorCode.IMAP_INVALID_STATE);
    }
  }
}
