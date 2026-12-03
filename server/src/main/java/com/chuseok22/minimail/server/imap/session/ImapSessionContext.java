package com.chuseok22.minimail.server.imap.session;

import com.chuseok22.minimail.server.common.MailServerException;
import com.chuseok22.minimail.server.common.ServerErrorCode;
import com.chuseok22.minimail.server.mailbox.Mailbox;
import com.chuseok22.minimail.server.member.Member;
import java.util.Arrays;
import java.util.List;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

@Getter
@Slf4j
public class ImapSessionContext {

  private ImapSessionState imapSessionState = ImapSessionState.NOT_AUTHENTICATED;
  private Member member;
  private Mailbox mailbox;
  private boolean readOnly; // EXAMINE의 경우 readOnly
  private List<Long> uids = List.of(); // 선택 시점의 UID 목록

  /**
   * 로그인 성공 시
   */
  public void authenticate(Member member) {
    this.member = member;
    imapSessionState = ImapSessionState.AUTHENTICATED;
  }

  /**
   * 메일함 선택 성공 시 - SELECTED 상태 변경
   */
  public void select(Mailbox mailbox, boolean readOnly, List<Long> uids) {
    this.mailbox = mailbox;
    this.readOnly = readOnly;
    this.uids = List.copyOf(uids);
    this.imapSessionState = ImapSessionState.SELECTED;
  }

  /**
   * 메일함 선택 해제 - SELECTED 상태였다면 AUTHENTICATED 상태로 돌아감
   */
  public void clearSelection() {
    this.mailbox = null;
    this.readOnly = false;
    this.uids = List.of();
    if (imapSessionState == ImapSessionState.SELECTED) {
      imapSessionState = ImapSessionState.AUTHENTICATED;
    }
  }

  /**
   * 로그아웃
   */
  public void logout() {
    clearSelection();
    this.member = null;
    this.imapSessionState = ImapSessionState.LOGOUT;
  }

  /**
   * IMAP 세션 기대 상태 검증
   */
  public void requireState(ImapSessionState... expectedStates) {
    if (!Arrays.asList(expectedStates).contains(imapSessionState)) {
      log.warn("IMAP 세션 상태가 올바르지 않습니다. 현재상태: {}, 기대한 상태: {}", imapSessionState, Arrays.toString(expectedStates));
      throw new MailServerException(ServerErrorCode.IMAP_INVALID_STATE);
    }
  }

  /**
   * IMAP 세션 로그인 상태 검증
   */
  public void requireAuthenticatedState() {
    if (imapSessionState != ImapSessionState.AUTHENTICATED && imapSessionState != ImapSessionState.SELECTED) {
      log.warn("IMAP 세션이 로그인 상태가 아닙니다. 현재상태: {}", imapSessionState);
      throw new MailServerException(ServerErrorCode.IMAP_INVALID_STATE);
    }
  }
}
