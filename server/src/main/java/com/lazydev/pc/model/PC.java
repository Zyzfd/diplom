package com.lazydev.pc.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Date;
import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonFormat;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "pcs")
public class PC {
  @Id
  @GeneratedValue(strategy = GenerationType.AUTO)
  @Getter
  private Long id;

  @Column(nullable = false, length = 64)
  @NotBlank
  @Size(min = 1, max = 64)
  @Getter
  @Setter
  private String name;

  @Column(nullable = false, length = 64)
  @NotBlank
  @Size(min = 4, max = 64)
  @Getter
  @Setter
  private String ip;

  @Column(nullable = false, unique = true, length = 64)
  @NotBlank
  @Getter
  @Setter
  private String mac;

  @Column(nullable = false, length = 64)
  @NotBlank
  @Getter
  @Setter
  private String os;

  @Column(nullable = false)
  @NotNull
  @Getter
  @Setter
  private Boolean alive;

  @Column(nullable = false)
  @NotNull
  @Getter
  @Setter
  @JsonFormat(pattern = "dd-MM-yyyy")
  private Date registrationDate;

  @Column(nullable = false)
  @NotNull
  @Getter
  @Setter
  private Boolean isUpdate;

  @NotNull
  @Getter
  @Setter
  @ManyToOne
  @JsonBackReference
  private PCGroup pcGroup;

  public PC(String name, String ip, String mac, String os, Boolean alive, PCGroup pcGroup) {
    this.name = name;
    this.ip = ip;
    this.mac = mac;
    this.os = os;
    this.alive = alive;
    this.isUpdate = false;
    this.pcGroup = pcGroup;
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
        Objects.equals(registrationDate, pc.registrationDate) &&
        Objects.equals(pcGroup, pc.pcGroup);
  }

  @Override
  public int hashCode() {
    return Objects.hash(id, name, ip, mac, os, registrationDate, pcGroup);
  }
}
