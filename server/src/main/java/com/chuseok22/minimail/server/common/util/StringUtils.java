package com.chuseok22.minimail.server.common.util;

import lombok.experimental.UtilityClass;

@UtilityClass
public class StringUtils {

  public static boolean isNullOrBlank(String value) {
    return value == null || value.isBlank();
  }
}
