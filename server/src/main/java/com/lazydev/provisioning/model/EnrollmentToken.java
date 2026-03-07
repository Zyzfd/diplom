package com.lazydev.provisioning.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Date;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "enrollment_tokens")
public class EnrollmentToken {
  @Id
  @GeneratedValue(strategy = GenerationType.AUTO)
  @Getter
  private Long id;

  @Column(nullable = false, length = 128)
  @NotBlank
  @Size(min = 1, max = 128)
  @Getter
  @Setter
  private String tokenHash;

  @Column(nullable = false, length = 64)
  @NotBlank
  @Size(min = 1, max = 64)
  @Getter
  @Setter
  private String pcGroupName;

  @Column(nullable = false)
  @NotNull
  @Getter
  @Setter
  private Boolean enabled;

  @Column(nullable = false)
  @NotNull
  @Getter
  @Setter
  private Date createdAt;

  @Column(nullable = false)
  @NotNull
  @Getter
  @Setter
  private Date expiresAt;

  @Column(nullable = false)
  @NotNull
  @Min(0)
  @Getter
  @Setter
  private Integer usedCount;

  @Column(nullable = false)
  @NotNull
  @Min(1)
  @Max(1000)
  @Getter
  @Setter
  private Integer maxUses;

  @Column(nullable = true)
  @Getter
  @Setter
  private Date consumedAt;

  @Column(nullable = true)
  @Getter
  @Setter
  private Long provisioningJobId;
}
