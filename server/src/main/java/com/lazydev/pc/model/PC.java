package com.lazydev.pc.model;

import java.util.Date;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "pcs")
public class PC {
  @Id
  @GeneratedValue(strategy = GenerationType.AUTO)
  private Long id;
  @Column(nullable = false, length = 64)
  @NotBlank
  @Size(min = 1, max = 64)
  private String name;
  @Column(nullable = false, length = 64)
  @NotBlank
  @Size(min = 4, max = 64)
  private String ip;
  @Column(nullable = false, length = 64)
  @NotBlank
  private String mac;
  @Column(nullable = false, unique = true, length = 64)
  @NotBlank
  private String os;
  @Column(nullable = false)
  @NotNull
  private Boolean alive;
  @Column(nullable = false)
  @NotNull
  private Date registrationDate;

  public PC() {
  }

  public PC(String name, String ip, String mac, String os, Boolean alive) {
    this.name = name;
    this.ip = ip;
    this.mac = mac;
    this.os = os;
    this.alive = alive;
  }

  public Long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getIp() {
    return ip;
  }

  public void setIp(String ip) {
    this.ip = ip;
  }

  public String getMac() {
    return mac;
  }

  public void setMac(String mac) {
    this.mac = mac;
  }

  public String getOs() {
    return os;
  }

  public void setOs(String os) {
    this.os = os;
  }

  public Boolean getAlive() {
    return alive;
  }

  public void setAlive(Boolean alive) {
    this.alive = alive;
  }

  public Date getRegistrationDate() {
    return registrationDate;
  }

  public void setRegistrationDate(Date registrationDate) {
    this.registrationDate = registrationDate;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o)
      return true;
    if (o == null || getClass() != o.getClass())
      return false;
    PC pc = (PC) o;
    return Objects.equals(id, pc.id) &&
        Objects.equals(name, pc.name) &&
        Objects.equals(ip, pc.ip) &&
        Objects.equals(mac, pc.mac) &&
        Objects.equals(os, pc.os) &&
        Objects.equals(alive, pc.alive) &&
        Objects.equals(registrationDate, pc.registrationDate);
  }

  @Override
  public int hashCode() {
    return Objects.hash(id, name, ip, mac, os, alive, registrationDate);
  }
}
