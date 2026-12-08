package com.chuseok22.minimail.client.common;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 서버가 처음 시작할 때 넣는 시연용 계정(시드 회원). 비밀번호는 시연 전용 값이다.
 *
 * @author 백지훈
 */
@Getter
@RequiredArgsConstructor
public enum SeedAccount {
  KOEUN("koeun@minimail.test", "koeun"),
  JIHOON("jihoon@minimail.test", "jihoon"),
  SUNGJO("sungjo@minimail.test", "sungjo");

  private final String address;
  private final String password;
}
