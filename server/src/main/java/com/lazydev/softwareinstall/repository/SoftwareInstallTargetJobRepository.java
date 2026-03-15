package com.lazydev.softwareinstall.repository;

import com.lazydev.softwareinstall.model.SoftwareInstallTargetJob;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SoftwareInstallTargetJobRepository
    extends JpaRepository<SoftwareInstallTargetJob, Long> {
  List<SoftwareInstallTargetJob> findByJobIdOrderById(Long jobId);
}
