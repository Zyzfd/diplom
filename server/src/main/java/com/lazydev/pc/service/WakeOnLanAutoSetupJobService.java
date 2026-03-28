package com.lazydev.pc.service;

import com.lazydev.pc.model.PCWolAutoSetupJobDto;
import com.lazydev.pc.model.PCWolAutoSetupJobStatus;
import com.lazydev.pc.model.PCWolAutoSetupResultDto;
import com.lazydev.pc.model.PCWolDto;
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
public class WakeOnLanAutoSetupJobService {
  private static final Duration FINISHED_JOB_RETENTION = Duration.ofHours(6);

  private final WakeOnLanAutoSetupService wakeOnLanAutoSetupService;
  private final PCService pcService;
  private final Executor executor;

  public WakeOnLanAutoSetupJobService(
      WakeOnLanAutoSetupService wakeOnLanAutoSetupService,
      PCService pcService,
      @Qualifier("wakeOnLanAutoSetupExecutor") Executor executor) {
    this.wakeOnLanAutoSetupService = wakeOnLanAutoSetupService;
    this.pcService = pcService;
    this.executor = executor;
  }

  private final Map<String, JobState> jobs = new ConcurrentHashMap<>();
  private final Map<Long, String> activeJobsByPc = new ConcurrentHashMap<>();

  public PCWolAutoSetupJobDto start(Long pcId, PCWolDto request) {
    cleanupExpiredJobs();
    pcService.findById(pcId);

    String activeJobId = activeJobsByPc.get(pcId);
    if (activeJobId != null) {
      JobState activeJob = jobs.get(activeJobId);
      if (activeJob != null && !activeJob.isFinished()) {
        log.info("Wake-on-LAN auto-setup already running: pcId={}, jobId={}, status={}",
            pcId, activeJob.jobId, activeJob.status);
        return activeJob.toDto();
      }
      activeJobsByPc.remove(pcId, activeJobId);
    }

    JobState job = new JobState(UUID.randomUUID().toString(), pcId);
    jobs.put(job.jobId, job);
    activeJobsByPc.put(pcId, job.jobId);

    executor.execute(() -> runJob(job, request));
    log.info("Wake-on-LAN auto-setup queued: pcId={}, jobId={}", pcId, job.jobId);
    return job.toDto();
  }

  public PCWolAutoSetupJobDto get(Long pcId, String jobId) {
    cleanupExpiredJobs();
    JobState job = jobs.get(jobId);
    if (job == null || !job.pcId.equals(pcId)) {
      throw new IllegalStateException("Не найдена задача автонастройки Wake-on-LAN: " + jobId);
    }
    return job.toDto();
  }

  private void runJob(JobState job, PCWolDto request) {
    job.markRunning();
    log.info("Wake-on-LAN auto-setup started: pcId={}, jobId={}", job.pcId, job.jobId);
    try {
      PCWolAutoSetupResultDto result = wakeOnLanAutoSetupService.autoConfigure(job.pcId, request);
      job.markSucceeded(result);
      log.info("Wake-on-LAN auto-setup finished: pcId={}, jobId={}, broadcastIp={}, wolPort={}",
          job.pcId, job.jobId, result.getBroadcastIp(), result.getWolPort());
    } catch (RuntimeException ex) {
      job.markFailed(ex);
      log.warn("Wake-on-LAN auto-setup failed: pcId={}, jobId={}, error={}",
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
    private volatile PCWolAutoSetupJobStatus status = PCWolAutoSetupJobStatus.PENDING;
    private volatile String message = "Автонастройка Wake-on-LAN поставлена в очередь.";
    private volatile String commandResult;
    private volatile String broadcastIp;
    private volatile Integer wolPort;
    private volatile Date startedAt;
    private volatile Date finishedAt;

    private JobState(String jobId, Long pcId) {
      this.jobId = jobId;
      this.pcId = pcId;
    }

    private synchronized void markRunning() {
      status = PCWolAutoSetupJobStatus.RUNNING;
      startedAt = new Date();
      message = "Автонастройка Wake-on-LAN выполняется.";
    }

    private synchronized void markSucceeded(PCWolAutoSetupResultDto result) {
      status = PCWolAutoSetupJobStatus.SUCCEEDED;
      message = result.getMessage();
      commandResult = result.getCommandResult();
      broadcastIp = result.getBroadcastIp();
      wolPort = result.getWolPort();
      finishedAt = new Date();
    }

    private synchronized void markFailed(RuntimeException ex) {
      status = PCWolAutoSetupJobStatus.FAILED;
      finishedAt = new Date();
      message = StringUtils.hasText(ex.getMessage())
          ? ex.getMessage()
          : "Не удалось выполнить автонастройку Wake-on-LAN";
    }

    private boolean isFinished() {
      return status == PCWolAutoSetupJobStatus.SUCCEEDED
          || status == PCWolAutoSetupJobStatus.FAILED;
    }

    private boolean isExpired(long cutoffMillis) {
      return finishedAt != null && finishedAt.getTime() < cutoffMillis;
    }

    private PCWolAutoSetupJobDto toDto() {
      return new PCWolAutoSetupJobDto(
          jobId,
          pcId,
          status,
          message,
          commandResult,
          broadcastIp,
          wolPort,
          createdAt,
          startedAt,
          finishedAt);
    }
  }
}
