package com.lazydev.provisioning.repository;

import com.lazydev.provisioning.model.ProvisioningCredential;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProvisioningCredentialRepository
    extends JpaRepository<ProvisioningCredential, Long> {
  Optional<ProvisioningCredential> findByNameIgnoreCase(String name);
}
