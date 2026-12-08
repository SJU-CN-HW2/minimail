package com.chuseok22.minimail.server.pop3.command;

import com.chuseok22.minimail.server.common.MailServerException;
import com.chuseok22.minimail.server.common.ServerErrorCode;
import java.util.Locale;

/**
 * @author 이고은
 */
public record Pop3Request(Pop3Command command, String argument) {

  private static final String SEPARATOR = " ";
  private static final int COMMAND_AND_ARGUMENT = 2;
  private static final String NO_ARGUMENT = "";

  public static Pop3Request parse(String line) {
    String[] parts = line.split(SEPARATOR, COMMAND_AND_ARGUMENT);
    String argument = parts.length == COMMAND_AND_ARGUMENT ? parts[1] : NO_ARGUMENT;
    return new Pop3Request(toCommand(parts[0]), argument);
  }

  private static Pop3Command toCommand(String keyword) {
    try {
      return Pop3Command.valueOf(keyword.toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException exception) {
      throw new MailServerException(ServerErrorCode.POP3_INVALID_COMMAND, exception);
    }
  }

  public boolean hasArgument() {
    return !argument.isEmpty();
  }

  public String requiredArgument() {
    if (!hasArgument()) {
      throw new MailServerException(ServerErrorCode.POP3_INVALID_ARGUMENT);
    }
    return argument;
  }

  public int messageNumber() {
    try {
      return Integer.parseInt(argument);
    } catch (NumberFormatException exception) {
      throw new MailServerException(ServerErrorCode.POP3_INVALID_ARGUMENT, exception);
    }
  }
}
