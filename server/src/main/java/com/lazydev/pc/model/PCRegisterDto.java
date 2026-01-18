package com.lazydev.pc.model;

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

  public PCRegisterDto(PC pc) {
    this.id = pc.getId();
    this.name = pc.getName();
    this.ip = pc.getIp();
    this.mac = pc.getMac();
    this.os = pc.getOs();
    this.pcGroup = pc.getPcGroup().getName();
  }
}
