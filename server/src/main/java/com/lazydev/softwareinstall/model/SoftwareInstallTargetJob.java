package com.lazydev.softwareinstall.model;

import com.lazydev.pc.model.PC;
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
import jakarta.persistence.Table;
import java.util.Date;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "software_install_target_jobs")
@Getter
@Setter
@NoArgsConstructor
public class SoftwareInstallTargetJob {
  @Id
  @GeneratedValue(strategy = GenerationType.AUTO)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "job_id", nullable = false)
  private SoftwareInstallJob job;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "pc_id", nullable = false)
  private PC pc;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 16)
  private SoftwareInstallStatus status;

  @Column(length = 512)
  private String statusMessage;

  private Date startedAt;

  private Date finishedAt;

  @Column(columnDefinition = "TEXT")
  private String executionLog;
}
