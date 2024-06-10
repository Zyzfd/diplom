package com.lazydev.pc.model;

import java.util.Date;

public class PCAlivenessDto {
  private Long id;
  private String name;
  private String ip;
  private String mac;
  private String os;
  private Boolean alive;
  private Date registrationDate;
  private int aliveTime;

  public PCAlivenessDto() {
  }

  public PCAlivenessDto(Long id, String name, String ip, String mac, String os, Boolean alive, Date registrationDate,
      int aliveTime) {
    this.id = id;
    this.name = name;
    this.ip = ip;
    this.mac = mac;
    this.os = os;
    this.alive = alive;
    this.registrationDate = registrationDate;
    this.aliveTime = aliveTime;
  }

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

  public Long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public String getIp() {
    return ip;
  }

  public String getMac() {
    return mac;
  }

  public String getOs() {
    return os;
  }

  public Boolean getAlive() {
    return alive;
  }

  public Date getRegistrationDate() {
    return registrationDate;
  }

  public int getAliveTime() {
    return aliveTime;
  }
}
