package com.lazydev.softwareinstall.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "software_install_jobs")
@Getter
@Setter
@NoArgsConstructor
public class SoftwareInstallJob {
  @Id
  @GeneratedValue(strategy = GenerationType.AUTO)
  private Long id;

  @ManyToOne(fetch = FetchType.EAGER)
  @JoinColumn(name = "software_package_id", nullable = false)
  private SoftwarePackage softwarePackage;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 16)
  private SoftwareInstallStatus status;

  @Column(length = 512)
  private String statusMessage;

  @Column(length = 512)
  private String serverUrl;

  @Column(nullable = false)
  private Date createdAt;

  private Date startedAt;

  private Date finishedAt;

  @Column(columnDefinition = "TEXT")
  private String executionLog;

  @OneToMany(mappedBy = "job", cascade = CascadeType.ALL, orphanRemoval = true)
  private List<SoftwareInstallTargetJob> targets = new ArrayList<>();
}
