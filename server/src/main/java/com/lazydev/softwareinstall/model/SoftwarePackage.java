package com.lazydev.softwareinstall.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Date;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "software_packages")
@Getter
@Setter
@NoArgsConstructor
public class SoftwarePackage {
  @Id
  @GeneratedValue(strategy = GenerationType.AUTO)
  private Long id;

  @Column(nullable = false, length = 128)
  private String name;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 32)
  private SoftwarePackageType type;

  @Column(length = 512)
  private String archiveStoragePath;

  @Column(length = 256)
  private String archiveOriginalFileName;

  @Column(length = 512)
  private String selectedMsiPath;

  @Column(columnDefinition = "TEXT")
  private String selectedMstPathsJson;

  @Column(columnDefinition = "TEXT")
  private String installPropertiesJson;

  @Column(columnDefinition = "TEXT")
  private String additionalArgs;

  @Column(length = 256)
  private String wingetPackageId;

  @Column(length = 64)
  private String wingetVersion;

  @Column(length = 64)
  private String wingetSource;

  @Column(columnDefinition = "TEXT")
  private String wingetOverrideArgs;

  @Column(columnDefinition = "TEXT")
  private String debianPackagesJson;

  @Column(columnDefinition = "TEXT")
  private String archPackagesJson;

  @Column(columnDefinition = "TEXT")
  private String calculatePackagesJson;

  @Column(nullable = false)
  private Date createdAt;

  @Column(nullable = false)
  private Date updatedAt;
}
