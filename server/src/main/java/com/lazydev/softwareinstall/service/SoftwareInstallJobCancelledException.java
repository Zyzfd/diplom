package com.lazydev.softwareinstall.service;

class SoftwareInstallJobCancelledException extends RuntimeException {
  SoftwareInstallJobCancelledException(String message) {
    super(message);
  }
}
