package com.lazydev.pc.service;

import com.lazydev.pc.model.PCWolAutoSetupJobDto;
import com.lazydev.pc.model.PCWolAutoSetupJobStatus;
import com.lazydev.pc.model.PCWolAutoSetupResultDto;
import com.lazydev.pc.model.PCWolDto;
import com.lazydev.util.async.InMemoryPcJob;
import com.lazydev.util.async.InMemoryPcJobRegistry;
import java.time.Duration;
import java.util.Date;
import java.util.UUID;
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
  private final InMemoryPcJobRegistry<JobState, PCWolAutoSetupJobDto> jobRegistry =
      new InMemoryPcJobRegistry<>(FINISHED_JOB_RETENTION);

  public WakeOnLanAutoSetupJobService(
      WakeOnLanAutoSetupService wakeOnLanAutoSetupService,
      PCService pcService,
      @Qualifier("wakeOnLanAutoSetupExecutor") Executor executor) {
    this.wakeOnLanAutoSetupService = wakeOnLanAutoSetupService;
    this.pcService = pcService;
    this.executor = executor;
  }

  public PCWolAutoSetupJobDto start(Long pcId, PCWolDto request) {
    pcService.findById(pcId);

    JobState activeJob = jobRegistry.findActive(pcId);
    if (activeJob != null) {
      log.info("Wake-on-LAN auto-setup already running: pcId={}, jobId={}, status={}",
          pcId, activeJob.jobId, activeJob.status);
      return activeJob.toDto();
    }

    JobState job = jobRegistry.register(new JobState(UUID.randomUUID().toString(), pcId));

    executor.execute(() -> runJob(job, request));
    log.info("Wake-on-LAN auto-setup queued: pcId={}, jobId={}", pcId, job.jobId);
    return job.toDto();
  }

  public PCWolAutoSetupJobDto get(Long pcId, String jobId) {
    return jobRegistry.get(
        pcId,
        jobId,
        () -> new IllegalStateException(
            "Не найдена задача автонастройки Wake-on-LAN: " + jobId))
        .toDto();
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
      jobRegistry.clearActive(job);
    }
  }

  private static final class JobState implements InMemoryPcJob<PCWolAutoSetupJobDto> {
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

    @Override
    public String getJobId() {
      return jobId;
    }

    @Override
    public Long getPcId() {
      return pcId;
    }

    @Override
    public boolean isFinished() {
      return status == PCWolAutoSetupJobStatus.SUCCEEDED
          || status == PCWolAutoSetupJobStatus.FAILED;
    }

    @Override
    public boolean isExpired(long cutoffMillis) {
      return finishedAt != null && finishedAt.getTime() < cutoffMillis;
    }

    @Override
    public PCWolAutoSetupJobDto toDto() {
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
