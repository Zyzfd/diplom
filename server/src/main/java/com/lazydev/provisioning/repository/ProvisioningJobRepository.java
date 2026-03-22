package com.lazydev.provisioning.repository;

import com.lazydev.provisioning.model.ProvisioningJob;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProvisioningJobRepository extends JpaRepository<ProvisioningJob, Long> {
  List<ProvisioningJob> findTop50ByOrderByCreatedAtDesc();

  List<ProvisioningJob> findByCredentialIdOrderByCreatedAtDesc(Long credentialId);

  List<ProvisioningJob> findByTargetHostOrderByCreatedAtDesc(String targetHost);

  List<ProvisioningJob> findByPcNameIgnoreCaseOrderByCreatedAtDesc(String pcName);

  long countByCredentialId(Long credentialId);
}
