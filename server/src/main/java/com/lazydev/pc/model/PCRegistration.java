package com.lazydev.pc.model;

import java.time.LocalDateTime;
import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonFormat;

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
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "pc_registrations")
public class PCRegistration {
  @Id
  @GeneratedValue(strategy = GenerationType.AUTO)
  @Getter
  private Long id;

  @ManyToOne(cascade = { CascadeType.MERGE }, fetch = FetchType.EAGER)
  @JoinColumn(name = "pc", nullable = false)
  @Getter
  @Setter
  private PC pc;

  @Column(nullable = false, length = 64)
  @NotNull
  @Getter
  @Setter
  @JsonFormat(pattern = "dd-MM-yyyy")
  private LocalDateTime dateTime;

  @Column(nullable = false, length = 64)
  @NotNull
  @Getter
  @Setter
  private Boolean alive;

  public PCRegistration(PC pc, LocalDateTime dateTime, Boolean alive) {
    this.pc = pc;
    this.dateTime = dateTime;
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
