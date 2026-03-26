package com.lazydev.softwareinstall.model;

import java.util.Date;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SoftwareInstallJobDto {
  private Long id;
  private Long packageId;
  private String packageName;
  private SoftwarePackageType packageType;
  private SoftwareInstallStatus status;
  private String statusMessage;
  private String serverUrl;
  private Date createdAt;
  private Date startedAt;
  private Date finishedAt;
  private String executionLog;
  private long succeededCount;
  private long failedCount;
  private long skippedCount;
  private long runningCount;
  private long pendingCount;
  private List<SoftwareInstallTargetJobDto> targets;
}
