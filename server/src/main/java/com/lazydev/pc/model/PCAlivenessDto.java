package com.lazydev.pc.model;

import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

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
  @JsonFormat(pattern = "dd-MM-yyyy")
  private Date registrationDate;
  @Getter
  @Setter
  private Boolean isUpdate;
  @Getter
  @Setter
  private PCGroup pcGroup;
  @Getter
  @Setter
  private Long aliveTime;

  public PCAlivenessDto(PC pc) {
    this.id = pc.getId();
    this.name = pc.getName();
    this.ip = pc.getIp();
    this.mac = pc.getMac();
    this.os = pc.getOs();
    this.alive = pc.getAlive();
    this.registrationDate = pc.getRegistrationDate();
    this.isUpdate = pc.getIsUpdate();
    this.pcGroup = pc.getPcGroup();
    this.aliveTime = (long) 0;
  }
}
