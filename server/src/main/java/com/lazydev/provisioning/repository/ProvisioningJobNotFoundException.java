package com.lazydev.provisioning.repository;

public class ProvisioningJobNotFoundException extends RuntimeException {
  public ProvisioningJobNotFoundException(Long id) {
    super(String.format("Provisioning job with id [%s] is not found", id));
  }
}
