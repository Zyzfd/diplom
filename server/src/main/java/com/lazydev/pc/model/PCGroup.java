package com.lazydev.pc.model;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Objects;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "pcgroups")
public class PCGroup {
  @Id
  @GeneratedValue(strategy = GenerationType.AUTO)
  @Getter
  private Long id;

  @Column(nullable = false, length = 64, unique = true)
  @NotBlank
  @Size(min = 1, max = 64)
  @Getter
  @Setter
  private String name;

  @OneToMany(mappedBy = "pcGroup", fetch = FetchType.EAGER)
  @JsonManagedReference
  @Getter
  @Setter
  private List<PC> pcs;

  public PCGroup(String name) {
    this.name = name;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o)
      return true;
    if (o == null || getClass() != o.getClass())
      return false;
    PCGroup pcGroup = (PCGroup) o;
    return Objects.equals(id, pcGroup.id) && Objects.equals(name, pcGroup.name);
  }

  @Override
  public int hashCode() {
    return Objects.hash(id, name);
  }
}
