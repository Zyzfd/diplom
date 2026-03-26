package com.lazydev.pc.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class PCWolAutoSetupResultDto {
  private final String message;
  private final String commandResult;
  private final String broadcastIp;
  private final Integer wolPort;
}
