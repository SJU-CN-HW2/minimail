package com.chuseok22.minimail.server.smtp.reply;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * SMTP 응답 코드 (RFC 5321 4.2)
 *
 * @author 송성조
 */
@Getter
@RequiredArgsConstructor
public enum SmtpReply {

  SERVICE_READY(220, "minimail.test Service ready"),
  CLOSING(221, "minimail.test Service closing transmission channel"),
  OK(250, "OK"),
  HELLO(250, "minimail.test"),
  START_MAIL_INPUT(354, "Start mail input; end with <CRLF>.<CRLF>"),
  SERVICE_NOT_AVAILABLE(421, "minimail.test Service not available, closing transmission channel"),
  LOCAL_ERROR(451, "Requested action aborted: local error in processing"),
  SYNTAX_ERROR(500, "Syntax error, command unrecognized"),
  PARAMETER_ERROR(501, "Syntax error in parameters or arguments"),
  NOT_IMPLEMENTED(502, "Command not implemented"),
  BAD_SEQUENCE(503, "Bad sequence of commands"),
  MAILBOX_UNAVAILABLE(550, "Requested action not taken: mailbox unavailable"),
  EXCEEDED_STORAGE(552, "Requested mail action aborted: exceeded storage allocation");

  private final int code;
  private final String message;

  public String toLine() {
    return code + " " + message;
  }
}
