package com.lazydev.provisioning.repository;

public class ProvisioningCredentialNotFoundException extends RuntimeException {
  public ProvisioningCredentialNotFoundException(Long id) {
    super(String.format("Provisioning credential with id [%s] is not found", id));
  }
}
