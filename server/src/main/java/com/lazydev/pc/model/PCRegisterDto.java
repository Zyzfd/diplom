package com.lazydev.pc.model;

public class PCRegisterDto {
  private Long id;
  private String name;
  private String ip;
  private String mac;
  private String os;
  private Boolean alive;

  public PCRegisterDto() {
  }

  public PCRegisterDto(Long id, String name, String ip, String mac, String os, Boolean alive) {
    this.id = id;
    this.name = name;
    this.ip = ip;
    this.mac = mac;
    this.os = os;
    this.alive = alive;
  }

  public PCRegisterDto(PC pc) {
    this.id = pc.getId();
    this.name = pc.getName();
    this.ip = pc.getIp();
    this.mac = pc.getMac();
    this.os = pc.getOs();
    this.alive = pc.getAlive();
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
}
