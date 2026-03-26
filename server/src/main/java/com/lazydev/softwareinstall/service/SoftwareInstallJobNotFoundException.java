package com.lazydev.softwareinstall.service;

public class SoftwareInstallJobNotFoundException extends RuntimeException {
  public SoftwareInstallJobNotFoundException(Long id) {
    super("Software install job not found: " + id);
  }
}
