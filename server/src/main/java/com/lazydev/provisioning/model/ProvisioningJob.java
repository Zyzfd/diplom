package com.lazydev.provisioning.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Date;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "provisioning_jobs")
public class ProvisioningJob {
  @Id
  @GeneratedValue(strategy = GenerationType.AUTO)
  @Getter
  private Long id;

  @Column(nullable = false, length = 128)
  @NotBlank
  @Size(min = 1, max = 128)
  @Getter
  @Setter
  private String targetHost;

  @Column(nullable = false)
  @NotNull
  @Min(1)
  @Max(65535)
  @Getter
  @Setter
  private Integer targetPort;

  @Column(nullable = false, length = 16)
  @NotNull
  @Enumerated(EnumType.STRING)
  @Getter
  @Setter
  private ProvisioningTargetOs targetOs;

  @Column(nullable = false, length = 16)
  @NotNull
  @Enumerated(EnumType.STRING)
  @Getter
  @Setter
  private ProvisioningJobStatus status;

  @Column(nullable = true, length = 512)
  @Size(max = 512)
  @Getter
  @Setter
  private String statusMessage;

  @Lob
  @Column(nullable = true)
  @Getter
  @Setter
  private String executionLog;

  @Column(nullable = false)
  @NotNull
  @Getter
  @Setter
  private Date createdAt;

  @Column(nullable = true)
  @Getter
  @Setter
  private Date startedAt;

  @Column(nullable = true)
  @Getter
  @Setter
  private Date finishedAt;

  @Column(nullable = true)
  @Getter
  @Setter
  private Long enrollmentTokenId;

  @Column(nullable = true)
  @Getter
  @Setter
  private Date enrollmentTokenExpiresAt;

  @Column(nullable = false, length = 256)
  @NotBlank
  @Size(min = 1, max = 256)
  @Getter
  @Setter
  private String serverUrl;

  @Column(nullable = false, length = 64)
  @NotBlank
  @Size(min = 1, max = 64)
  @Getter
  @Setter
  private String pcGroup;

  @Column(nullable = false, length = 64)
  @NotBlank
  @Size(min = 1, max = 64)
  @Getter
  @Setter
  private String adapter;

  @Column(nullable = true, length = 64)
  @Size(max = 64)
  @Getter
  @Setter
  private String pcName;

  @Column(nullable = false)
  @NotNull
  @Min(1)
  @Max(65535)
  @Getter
  @Setter
  private Integer machinePort;

  @Column(nullable = false, length = 512)
  @NotBlank
  @Size(min = 1, max = 512)
  @Getter
  @Setter
  private String clientDownloadUrl;

  @Column(nullable = false, length = 64)
  @NotBlank
  @Size(min = 1, max = 64)
  @Pattern(regexp = "^[A-Za-z0-9_-]+$",
      message = "serviceName allows only letters, numbers, underscore and dash")
  @Getter
  @Setter
  private String serviceName;

  @Column(nullable = false, length = 512)
  @NotBlank
  @Size(min = 1, max = 512)
  @Getter
  @Setter
  private String clientInstallPath;

  @Column(nullable = false, length = 512)
  @NotBlank
  @Size(min = 1, max = 512)
  @Getter
  @Setter
  private String configPath;

  @Column(nullable = false)
  @NotNull
  @Getter
  @Setter
  private Boolean useSudo;

  @NotNull
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "credential_id", nullable = false)
  @Getter
  @Setter
  private ProvisioningCredential credential;
}
