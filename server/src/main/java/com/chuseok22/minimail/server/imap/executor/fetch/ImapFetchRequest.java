package com.chuseok22.minimail.server.imap.executor.fetch;

import java.util.List;

/**
 * FETCH 로 요청한 항목 - 일반 항목과 본문 섹션을 각각 요청 순서대로 담음
 * ex) (FLAGS BODY.PEEK[HEADER] UID) -> dataItems [FLAGS, UID], bodySections [BODY.PEEK[HEADER]]
 *
 * @author 백지훈
 */
public record ImapFetchRequest(
  List<ImapFetchDataItem> dataItems,
  List<ImapBodySection> bodySections
) {

  public ImapFetchRequest {
    dataItems = List.copyOf(dataItems);
    bodySections = List.copyOf(bodySections);
  }
}
