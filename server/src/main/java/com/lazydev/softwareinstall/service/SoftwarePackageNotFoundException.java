package com.lazydev.softwareinstall.service;

public class SoftwarePackageNotFoundException extends RuntimeException {
  public SoftwarePackageNotFoundException(Long id) {
    super("Software package not found: " + id);
  }
}
