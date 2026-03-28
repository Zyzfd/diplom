package com.lazydev.remotedesktop.service;

import com.lazydev.pc.service.PCService;
import com.lazydev.remotedesktop.model.RemoteDesktopAutoSetupJobDto;
import com.lazydev.remotedesktop.model.RemoteDesktopAutoSetupJobStatus;
import com.lazydev.remotedesktop.model.RemoteDesktopAutoSetupRequestDto;
import com.lazydev.remotedesktop.model.RemoteDesktopAutoSetupResultDto;
import com.lazydev.remotedesktop.model.RemoteDesktopProtocol;
import java.time.Duration;
import java.util.Date;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@Log4j2
public class RemoteDesktopAutoSetupJobService {
  private static final Duration FINISHED_JOB_RETENTION = Duration.ofHours(6);

  private final RemoteDesktopService remoteDesktopService;
  private final PCService pcService;
  private final Executor executor;

  public RemoteDesktopAutoSetupJobService(
      RemoteDesktopService remoteDesktopService,
      PCService pcService,
      @Qualifier("remoteDesktopAutoSetupExecutor") Executor executor) {
    this.remoteDesktopService = remoteDesktopService;
    this.pcService = pcService;
    this.executor = executor;
  }

  private final Map<String, JobState> jobs = new ConcurrentHashMap<>();
  private final Map<Long, String> activeJobsByPc = new ConcurrentHashMap<>();

  public RemoteDesktopAutoSetupJobDto start(Long pcId, RemoteDesktopAutoSetupRequestDto request) {
    cleanupExpiredJobs();
    pcService.findById(pcId);

    String activeJobId = activeJobsByPc.get(pcId);
    if (activeJobId != null) {
      JobState activeJob = jobs.get(activeJobId);
      if (activeJob != null && !activeJob.isFinished()) {
        log.info("Remote desktop auto-setup already running: pcId={}, jobId={}, status={}",
            pcId, activeJob.jobId, activeJob.status);
        return activeJob.toDto();
      }
      activeJobsByPc.remove(pcId, activeJobId);
    }

    JobState job = new JobState(UUID.randomUUID().toString(), pcId);
    jobs.put(job.jobId, job);
    activeJobsByPc.put(pcId, job.jobId);

    executor.execute(() -> runJob(job, request));
    log.info("Remote desktop auto-setup queued: pcId={}, jobId={}", pcId, job.jobId);
    return job.toDto();
  }

  public RemoteDesktopAutoSetupJobDto get(Long pcId, String jobId) {
    cleanupExpiredJobs();
    JobState job = jobs.get(jobId);
    if (job == null || !job.pcId.equals(pcId)) {
      throw new RemoteDesktopException(
          "Не найдена задача автонастройки удаленного доступа: " + jobId);
    }
    return job.toDto();
  }

  private void runJob(JobState job, RemoteDesktopAutoSetupRequestDto request) {
    job.markRunning();
    log.info("Remote desktop auto-setup started: pcId={}, jobId={}", job.pcId, job.jobId);
    try {
      RemoteDesktopAutoSetupResultDto result = remoteDesktopService.autoConfigure(job.pcId, request);
      job.markSucceeded(result);
      log.info("Remote desktop auto-setup finished: pcId={}, jobId={}, protocol={}",
          job.pcId, job.jobId, result.getProtocol());
    } catch (RuntimeException ex) {
      job.markFailed(ex);
      log.warn("Remote desktop auto-setup failed: pcId={}, jobId={}, error={}",
          job.pcId, job.jobId, ex.getMessage(), ex);
    } finally {
      activeJobsByPc.remove(job.pcId, job.jobId);
    }
  }

  private void cleanupExpiredJobs() {
    long cutoffMillis = System.currentTimeMillis() - FINISHED_JOB_RETENTION.toMillis();
    jobs.values().removeIf(job -> job.isExpired(cutoffMillis));
  }

  private static final class JobState {
    private final String jobId;
    private final Long pcId;
    private final Date createdAt = new Date();
    private volatile RemoteDesktopAutoSetupJobStatus status = RemoteDesktopAutoSetupJobStatus.PENDING;
    private volatile String message = "Автонастройка удаленного доступа поставлена в очередь.";
    private volatile String commandResult;
    private volatile RemoteDesktopProtocol protocol;
    private volatile com.lazydev.remotedesktop.model.RemoteDesktopSettingsDto settings;
    private volatile Date startedAt;
    private volatile Date finishedAt;

    private JobState(String jobId, Long pcId) {
      this.jobId = jobId;
      this.pcId = pcId;
    }

    private synchronized void markRunning() {
      status = RemoteDesktopAutoSetupJobStatus.RUNNING;
      startedAt = new Date();
      message = "Автонастройка удаленного доступа выполняется.";
    }

    private synchronized void markSucceeded(RemoteDesktopAutoSetupResultDto result) {
      status = RemoteDesktopAutoSetupJobStatus.SUCCEEDED;
      protocol = result.getProtocol();
      message = result.getMessage();
      commandResult = result.getCommandResult();
      settings = result.getSettings();
      finishedAt = new Date();
    }

    private synchronized void markFailed(RuntimeException ex) {
      status = RemoteDesktopAutoSetupJobStatus.FAILED;
      finishedAt = new Date();
      message = StringUtils.hasText(ex.getMessage())
          ? ex.getMessage()
          : "Не удалось выполнить автонастройку удаленного доступа";
    }

    private boolean isFinished() {
      return status == RemoteDesktopAutoSetupJobStatus.SUCCEEDED
          || status == RemoteDesktopAutoSetupJobStatus.FAILED;
    }

    private boolean isExpired(long cutoffMillis) {
      return finishedAt != null && finishedAt.getTime() < cutoffMillis;
    }

    private RemoteDesktopAutoSetupJobDto toDto() {
      return new RemoteDesktopAutoSetupJobDto(
          jobId,
          pcId,
          status,
          message,
          commandResult,
          protocol,
          settings,
          createdAt,
          startedAt,
          finishedAt);
    }
  }
}
