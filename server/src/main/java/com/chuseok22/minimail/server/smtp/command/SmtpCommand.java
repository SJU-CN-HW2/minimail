package com.chuseok22.minimail.server.smtp.command;

/**
 * @author 송성조
 */
public record SmtpCommand(
  SmtpCommandType commandType,
  String argument
) {

  public boolean hasArgument() {
    return !argument.isEmpty();
  }
}
