package com.chuseok22.minimail.client.demo;

/**
 * 시연의 한 단계.
 *
 * @param command 제목줄에 쓰는 명령 이름(예: {@code SELECT})
 * @param description 한 줄 설명
 * @param stateChange 이 단계로 바뀌는 프로토콜 상태 문구
 * @param action 실행할 동작. 연결이 필요한 단계는 연결 상태를 스스로 검사하며, 실패는 예외로 알린다
 *
 * @author 백지훈
 */
public record DemoStep(String command, String description, String stateChange, Runnable action) {}
