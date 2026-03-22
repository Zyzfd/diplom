package com.lazydev.pc.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
public class PCRegisterDto {
  @Getter
  private Long id;
  @Getter
  private String name;
  @Getter
  private String ip;
  @Getter
  private String mac;
  @Getter
  private String os;
  @Getter
  private String pcGroup;
  @Getter
  private String broadcastIp;
  @Getter
  private Integer wolPort;
  @Getter
  private String clientVersion;
  @Getter
  @Min(1)
  @Max(65535)
  private Integer clientPort;

  public PCRegisterDto(PC pc) {
    this.id = pc.getId();
    this.name = pc.getName();
    this.ip = pc.getIp();
    this.mac = pc.getMac();
    this.os = pc.getOs();
    this.pcGroup = pc.getPcGroup().getName();
    this.broadcastIp = pc.getBroadcastIp();
    this.wolPort = pc.getWolPort();
    this.clientVersion = pc.getClientVersion();
    this.clientPort = pc.getClientPort();
  }
}
