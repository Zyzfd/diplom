package com.lazydev.softwareinstall.model;

import java.util.Date;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SoftwareInstallTargetJobDto {
  private Long id;
  private Long pcId;
  private String pcName;
  private String pcIp;
  private String pcOs;
  private SoftwareInstallStatus status;
  private String statusMessage;
  private Date startedAt;
  private Date finishedAt;
  private String executionLog;
}
