package com.chuseok22.minimail.server.imap;

import java.util.List;

public record ImapCommand(
  String tag,
  ImapCommandType commandType,
  List<String> arguments
) {

}
