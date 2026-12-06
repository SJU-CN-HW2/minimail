package com.chuseok22.minimail.server.smtp.command;

public record SmtpCommand(
  SmtpCommandType commandType,
  String argument
) {

  public boolean hasArgument() {
    return !argument.isEmpty();
  }
}
