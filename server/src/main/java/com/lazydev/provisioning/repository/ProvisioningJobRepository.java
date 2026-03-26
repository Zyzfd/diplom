package com.lazydev.provisioning.repository;

import com.lazydev.provisioning.model.ProvisioningJob;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface ProvisioningJobRepository extends JpaRepository<ProvisioningJob, Long> {
  List<ProvisioningJob> findTop50ByOrderByCreatedAtDesc();

  List<ProvisioningJob> findByCredentialIdOrderByCreatedAtDesc(Long credentialId);

  List<ProvisioningJob> findByTargetHostOrderByCreatedAtDesc(String targetHost);

  List<ProvisioningJob> findByPcNameIgnoreCaseOrderByCreatedAtDesc(String pcName);

  @Query("""
      select new com.lazydev.provisioning.repository.ProvisioningJobSshUpdateInfo(
        j.id,
        j.targetHost,
        j.targetPort,
        j.targetOs,
        j.status,
        j.pcName,
        j.machinePort,
        j.serviceName,
        j.clientInstallPath,
        j.configPath,
        j.useSudo,
        c.id
      )
      from ProvisioningJob j
      join j.credential c
      where j.targetHost = :targetHost
      order by j.createdAt desc
      """)
  List<ProvisioningJobSshUpdateInfo> findSshUpdateInfoByTargetHostOrderByCreatedAtDesc(
      String targetHost);

  @Query("""
      select new com.lazydev.provisioning.repository.ProvisioningJobSshUpdateInfo(
        j.id,
        j.targetHost,
        j.targetPort,
        j.targetOs,
        j.status,
        j.pcName,
        j.machinePort,
        j.serviceName,
        j.clientInstallPath,
        j.configPath,
        j.useSudo,
        c.id
      )
      from ProvisioningJob j
      join j.credential c
      where lower(j.pcName) = lower(:pcName)
      order by j.createdAt desc
      """)
  List<ProvisioningJobSshUpdateInfo> findSshUpdateInfoByPcNameIgnoreCaseOrderByCreatedAtDesc(
      String pcName);

  long countByCredentialId(Long credentialId);
}
