package com.lazydev.softwareinstall.repository;

import com.lazydev.softwareinstall.model.SoftwarePackage;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SoftwarePackageRepository extends JpaRepository<SoftwarePackage, Long> {
  List<SoftwarePackage> findAllByOrderByCreatedAtDesc();
}
