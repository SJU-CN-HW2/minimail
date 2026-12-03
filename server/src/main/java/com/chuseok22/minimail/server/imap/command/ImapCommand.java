package com.chuseok22.minimail.server.imap.command;

import java.util.List;

public record ImapCommand(
  String tag,
  ImapCommandType commandType,
  List<String> arguments
) {

}
