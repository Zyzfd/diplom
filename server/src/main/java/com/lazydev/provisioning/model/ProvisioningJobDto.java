package com.lazydev.provisioning.model;

import java.util.Date;
import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
public class ProvisioningJobDto {
  @Getter
  private Long id;

  @Getter
  private ProvisioningJobStatus status;

  @Getter
  private String statusMessage;

  @Getter
  private String executionLog;

  @Getter
  private String targetHost;

  @Getter
  private Integer targetPort;

  @Getter
  private ProvisioningTargetOs targetOs;

  @Getter
  private Long credentialId;

  @Getter
  private String serverUrl;

  @Getter
  private String pcGroup;

  @Getter
  private String adapter;

  @Getter
  private String pcName;

  @Getter
  private Integer machinePort;

  @Getter
  private String clientDownloadUrl;

  @Getter
  private String serviceName;

  @Getter
  private String clientInstallPath;

  @Getter
  private String configPath;

  @Getter
  private Boolean useSudo;

  @Getter
  private Date createdAt;

  @Getter
  private Date startedAt;

  @Getter
  private Date finishedAt;

  @Getter
  private Long enrollmentTokenId;

  @Getter
  private Date enrollmentTokenExpiresAt;
}
