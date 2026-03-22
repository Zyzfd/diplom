package com.lazydev.softwareinstall.repository;

import com.lazydev.softwareinstall.model.SoftwareInstallStatus;

public interface SoftwareInstallTargetStatusCount {
  Long getJobId();

  SoftwareInstallStatus getStatus();

  long getTotal();
}
