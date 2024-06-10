package com.lazydev.pc.model;

import java.time.LocalDateTime;
import java.util.Objects;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;

@Entity
@Table(name = "pc_registrations")
public class PCRegistration {
  @Id
  @GeneratedValue(strategy = GenerationType.AUTO)
  private Long id;
  @ManyToOne(cascade = { CascadeType.MERGE }, fetch = FetchType.EAGER)
  @JoinColumn(name = "pc", nullable = false)
  private PC pc;
  @Column(nullable = false, length = 64)
  @NotBlank
  private LocalDateTime dateTime;
  @Column(nullable = false, length = 64)
  @NotBlank
  private Boolean alive;

  public PCRegistration() {
  }

  public PCRegistration(PC pc, LocalDateTime dateTime, Boolean alive) {
    this.pc = pc;
    this.dateTime = dateTime;
    this.alive = alive;
  }

  public Long getId() {
    return id;
  }

  public PC getPc() {
    return pc;
  }

  public void setPc(PC pc) {
    this.pc = pc;
  }

  public LocalDateTime getDateTime() {
    return dateTime;
  }

  public void setDateTime(LocalDateTime dateTime) {
    this.dateTime = dateTime;
  }

  public Boolean getAlive() {
    return alive;
  }

  public void setAlive(Boolean alive) {
    this.alive = alive;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o)
      return true;
    if (o == null || getClass() != o.getClass())
      return false;
    PCRegistration pcRegistration = (PCRegistration) o;
    return Objects.equals(id, pcRegistration.id) &&
        Objects.equals(pc, pcRegistration.pc) &&
        Objects.equals(dateTime, pcRegistration.dateTime) &&
        Objects.equals(alive, pcRegistration.alive);
  }

  @Override
  public int hashCode() {
    return Objects.hash(id, pc, dateTime, alive);
  }
}
