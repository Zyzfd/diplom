package com.lazydev.provisioning.repository;

import com.lazydev.provisioning.model.EnrollmentToken;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EnrollmentTokenRepository extends JpaRepository<EnrollmentToken, Long> {
  void deleteByProvisioningJobId(Long provisioningJobId);

  void deleteByProvisioningJobIdIn(List<Long> provisioningJobIds);
}
