package com.lazydev.provisioning.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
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
@Table(name = "provisioning_credentials")
public class ProvisioningCredential {
  @Id
  @GeneratedValue(strategy = GenerationType.AUTO)
  @Getter
  private Long id;

  @Column(nullable = false, unique = true, length = 64)
  @NotBlank
  @Size(min = 1, max = 64)
  @Getter
  @Setter
  private String name;

  @Column(nullable = false, length = 128)
  @NotBlank
  @Size(min = 1, max = 128)
  @Getter
  @Setter
  private String username;

  @Column(nullable = false, length = 32)
  @NotNull
  @Enumerated(EnumType.STRING)
  @Getter
  @Setter
  private ProvisioningCredentialAuthType authType;

  @Lob
  @Column(nullable = false)
  @NotBlank
  @Getter
  @Setter
  private String encryptedSecret;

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

  @Column(nullable = true)
  @Getter
  @Setter
  private Date updatedAt;

  public ProvisioningCredential(String name, String username,
      ProvisioningCredentialAuthType authType, String encryptedSecret,
      Boolean enabled, Date createdAt) {
    this.name = name;
    this.username = username;
    this.authType = authType;
    this.encryptedSecret = encryptedSecret;
    this.enabled = enabled;
    this.createdAt = createdAt;
    this.updatedAt = createdAt;
  }
}
