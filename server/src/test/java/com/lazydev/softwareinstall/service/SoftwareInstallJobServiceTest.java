package com.lazydev.softwareinstall.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lazydev.softwareinstall.model.SoftwareInstallJobPageDto;
import com.lazydev.softwareinstall.model.SoftwarePackage;
import com.lazydev.softwareinstall.model.SoftwarePackageType;
import com.lazydev.softwareinstall.model.SoftwareInstallJob;
import com.lazydev.softwareinstall.model.SoftwareInstallStatus;
import com.lazydev.softwareinstall.repository.SoftwareInstallJobRepository;
import com.lazydev.softwareinstall.repository.SoftwareInstallTargetJobRepository;
import com.lazydev.softwareinstall.repository.SoftwareInstallTargetStatusCount;
import java.lang.reflect.Proxy;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

class SoftwareInstallJobServiceTest {

  @Test
  void scheduleExecutionDefersExecutorUntilAfterCommit() {
    AtomicReference<Runnable> submitted = new AtomicReference<>();
    SoftwareInstallJobService service = new SoftwareInstallJobService(
        null, null, null, null, null, null, new ObjectMapper(), submitted::set);

    try {
      TransactionSynchronizationManager.initSynchronization();

      service.scheduleExecution(1L);

      assertThat(submitted.get()).isNull();
      TransactionSynchronizationManager.getSynchronizations()
          .forEach(TransactionSynchronization::afterCommit);
      assertThat(submitted.get()).isNotNull();
    } finally {
      if (TransactionSynchronizationManager.isSynchronizationActive()) {
        TransactionSynchronizationManager.clearSynchronization();
      }
    }
  }

  @Test
  void scheduleExecutionRunsImmediatelyWithoutTransaction() {
    AtomicReference<Runnable> submitted = new AtomicReference<>();
    SoftwareInstallJobService service = new SoftwareInstallJobService(
        null, null, null, null, null, null, new ObjectMapper(), submitted::set);

    service.scheduleExecution(1L);

    assertThat(submitted.get()).isNotNull();
  }

  @Test
  void deleteActiveJobRequiresForce() {
    SoftwareInstallJob activeJob = new SoftwareInstallJob();
    activeJob.setId(1L);
    activeJob.setStatus(SoftwareInstallStatus.RUNNING);
    AtomicBoolean deleted = new AtomicBoolean(false);
    SoftwareInstallJobRepository repository = stubJobRepository(activeJob, deleted);
    SoftwareInstallJobService service = new SoftwareInstallJobService(
        repository, null, null, null, null, null, new ObjectMapper(), runnable -> {
        });

    assertThatThrownBy(() -> service.delete(1L))
        .isInstanceOf(SoftwareInstallException.class)
        .hasMessageContaining("Cannot delete active software install job");
    assertThat(deleted.get()).isFalse();
  }

  @Test
  void deleteActiveJobWithForceRemovesIt() {
    SoftwareInstallJob activeJob = new SoftwareInstallJob();
    activeJob.setId(1L);
    activeJob.setStatus(SoftwareInstallStatus.RUNNING);
    AtomicBoolean deleted = new AtomicBoolean(false);
    SoftwareInstallJobRepository repository = stubJobRepository(activeJob, deleted);
    SoftwareInstallJobService service = new SoftwareInstallJobService(
        repository, null, null, null, null, null, new ObjectMapper(), runnable -> {
        });

    service.delete(1L, true);

    assertThat(deleted.get()).isTrue();
  }

  @Test
  void findJobsPageReturnsRequestedPageWithCounts() {
    SoftwarePackage softwarePackage = new SoftwarePackage();
    softwarePackage.setId(7L);
    softwarePackage.setName("Anaconda");
    softwarePackage.setType(SoftwarePackageType.WINDOWS_WINGET);

    SoftwareInstallJob firstJob = new SoftwareInstallJob();
    firstJob.setId(101L);
    firstJob.setSoftwarePackage(softwarePackage);
    firstJob.setCreatedAt(new Date());
    firstJob.setStatus(SoftwareInstallStatus.RUNNING);
    firstJob.setStatusMessage("Running");

    SoftwareInstallJob secondJob = new SoftwareInstallJob();
    secondJob.setId(102L);
    secondJob.setSoftwarePackage(softwarePackage);
    secondJob.setCreatedAt(new Date());
    secondJob.setStatus(SoftwareInstallStatus.FAILED);
    secondJob.setStatusMessage("Failed");

    AtomicReference<Pageable> requestedPageable = new AtomicReference<>();
    SoftwareInstallJobRepository repository = stubPagedJobRepository(
        List.of(firstJob, secondJob), requestedPageable);
    SoftwareInstallTargetJobRepository targetRepository = stubTargetRepository(List.of(
        statusCount(101L, SoftwareInstallStatus.RUNNING, 2),
        statusCount(101L, SoftwareInstallStatus.SUCCEEDED, 1),
        statusCount(102L, SoftwareInstallStatus.FAILED, 3)));
    SoftwareInstallJobService service = new SoftwareInstallJobService(
        repository, targetRepository, null, null, null, null, new ObjectMapper(), runnable -> {
        });

    SoftwareInstallJobPageDto result = service.findJobsPage(2, 15);

    assertThat(requestedPageable.get()).isNotNull();
    assertThat(requestedPageable.get().getPageNumber()).isEqualTo(2);
    assertThat(requestedPageable.get().getPageSize()).isEqualTo(15);
    assertThat(result.getPage()).isEqualTo(2);
    assertThat(result.getSize()).isEqualTo(15);
    assertThat(result.getTotalElements()).isEqualTo(32);
    assertThat(result.getTotalPages()).isEqualTo(3);
    assertThat(result.getContent()).hasSize(2);
    assertThat(result.getContent().getFirst().getRunningCount()).isEqualTo(2);
    assertThat(result.getContent().getFirst().getSucceededCount()).isEqualTo(1);
    assertThat(result.getContent().get(1).getFailedCount()).isEqualTo(3);
  }

  @Test
  void extractResultTextReturnsInnerResultFromClientJson() {
    SoftwareInstallJobService service = new SoftwareInstallJobService(
        null, null, null, null, null, null, new ObjectMapper(), runnable -> {
        });

    String result = service.extractResultText(
        "{\"result\":\"Successfully installed\\n  \\\\ \\n\"}");

    assertThat(result).contains("Successfully installed");
    assertThat(result).doesNotContain("\"result\"");
  }

  @Test
  void extractResultTextFallsBackToRawResponseWhenNotJson() {
    SoftwareInstallJobService service = new SoftwareInstallJobService(
        null, null, null, null, null, null, new ObjectMapper(), runnable -> {
        });

    String result = service.extractResultText("plain text");

    assertThat(result).isEqualTo("plain text");
  }

  @Test
  void sanitizeForStorageRemovesNullBytes() {
    SoftwareInstallJobService service = new SoftwareInstallJobService(
        null, null, null, null, null, null, new ObjectMapper(), runnable -> {
        });

    String result = service.sanitizeForStorage("msi\u0000log\u0000tail");

    assertThat(result).isEqualTo("msilogtail");
  }

  @Test
  void sanitizeForStorageRepairsMisdecodedUtf16LeRussianSegment() {
    SoftwareInstallJobService service = new SoftwareInstallJobService(
        null, null, null, null, null, null, new ObjectMapper(), runnable -> {
        });

    String result = service.sanitizeForStorage(
        "MSI: \u001f\u0004@\u0004>\u00044\u0004C\u0004:\u0004B\u0004:");

    assertThat(result).contains("MSI: Продукт:");
  }

  private SoftwareInstallJobRepository stubJobRepository(SoftwareInstallJob job,
      AtomicBoolean deleted) {
    return (SoftwareInstallJobRepository) Proxy.newProxyInstance(
        SoftwareInstallJobRepository.class.getClassLoader(),
        new Class[] {SoftwareInstallJobRepository.class},
        (proxy, method, args) -> switch (method.getName()) {
          case "findById" -> Optional.ofNullable(job);
          case "delete" -> {
            deleted.set(true);
            yield null;
          }
          case "existsById" -> !deleted.get();
          case "findAll" -> Page.empty();
          case "toString" -> "SoftwareInstallJobRepositoryStub";
          case "hashCode" -> System.identityHashCode(proxy);
          case "equals" -> proxy == args[0];
          default -> throw new UnsupportedOperationException(
              "Unexpected repository method: " + method.getName());
        });
  }

  private SoftwareInstallJobRepository stubPagedJobRepository(List<SoftwareInstallJob> jobs,
      AtomicReference<Pageable> requestedPageable) {
    return (SoftwareInstallJobRepository) Proxy.newProxyInstance(
        SoftwareInstallJobRepository.class.getClassLoader(),
        new Class[] {SoftwareInstallJobRepository.class},
        (proxy, method, args) -> switch (method.getName()) {
          case "findAll" -> {
            Pageable pageable = (Pageable) args[0];
            requestedPageable.set(pageable);
            yield new PageImpl<>(jobs, pageable, 42);
          }
          case "toString" -> "SoftwareInstallJobRepositoryPagedStub";
          case "hashCode" -> System.identityHashCode(proxy);
          case "equals" -> proxy == args[0];
          default -> throw new UnsupportedOperationException(
              "Unexpected repository method: " + method.getName());
        });
  }

  private SoftwareInstallTargetJobRepository stubTargetRepository(
      List<SoftwareInstallTargetStatusCount> counts) {
    return (SoftwareInstallTargetJobRepository) Proxy.newProxyInstance(
        SoftwareInstallTargetJobRepository.class.getClassLoader(),
        new Class[] {SoftwareInstallTargetJobRepository.class},
        (proxy, method, args) -> switch (method.getName()) {
          case "findStatusCountsByJobIds" -> counts;
          case "toString" -> "SoftwareInstallTargetJobRepositoryStub";
          case "hashCode" -> System.identityHashCode(proxy);
          case "equals" -> proxy == args[0];
          default -> throw new UnsupportedOperationException(
              "Unexpected repository method: " + method.getName());
        });
  }

  private SoftwareInstallTargetStatusCount statusCount(Long jobId,
      SoftwareInstallStatus status, long total) {
    return new SoftwareInstallTargetStatusCount() {
      @Override
      public Long getJobId() {
        return jobId;
      }

      @Override
      public SoftwareInstallStatus getStatus() {
        return status;
      }

      @Override
      public long getTotal() {
        return total;
      }
    };
  }
}
