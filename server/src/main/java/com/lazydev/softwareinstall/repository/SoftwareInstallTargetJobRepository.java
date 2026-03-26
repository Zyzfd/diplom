package com.lazydev.softwareinstall.repository;

import com.lazydev.softwareinstall.model.SoftwareInstallTargetJob;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface SoftwareInstallTargetJobRepository
    extends JpaRepository<SoftwareInstallTargetJob, Long> {
  List<SoftwareInstallTargetJob> findByJobIdOrderById(Long jobId);

  void deleteByPcId(Long pcId);

  @Query("""
      select t.job.id as jobId, t.status as status, count(t) as total
      from SoftwareInstallTargetJob t
      where t.job.id in :jobIds
      group by t.job.id, t.status
      """)
  List<SoftwareInstallTargetStatusCount> findStatusCountsByJobIds(
      @Param("jobIds") Collection<Long> jobIds);
}
