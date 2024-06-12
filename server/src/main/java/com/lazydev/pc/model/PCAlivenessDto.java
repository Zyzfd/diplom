package com.lazydev.pc.model;

import java.util.Date;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
public class PCAlivenessDto {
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
  private Boolean alive;
  @Getter
  private Date registrationDate;
  @Getter
  private int aliveTime;

  public PCAlivenessDto(PC pc) {
    this.id = pc.getId();
    this.name = pc.getName();
    this.ip = pc.getIp();
    this.mac = pc.getMac();
    this.os = pc.getOs();
    this.alive = pc.getAlive();
    this.registrationDate = pc.getRegistrationDate();
    this.aliveTime = 0;
  }
}
