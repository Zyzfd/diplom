package com.lazydev.util.async;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public class InMemoryPcJobRegistry<S extends InMemoryPcJob<D>, D> {
  private final long retentionMillis;
  private final Map<String, S> jobs = new ConcurrentHashMap<>();
  private final Map<Long, String> activeJobsByPc = new ConcurrentHashMap<>();

  public InMemoryPcJobRegistry(Duration retention) {
    this.retentionMillis = retention.toMillis();
  }

  public S findActive(Long pcId) {
    cleanupExpiredJobs();
    String activeJobId = activeJobsByPc.get(pcId);
    if (activeJobId == null) {
      return null;
    }

    S activeJob = jobs.get(activeJobId);
    if (activeJob != null && !activeJob.isFinished()) {
      return activeJob;
    }

    activeJobsByPc.remove(pcId, activeJobId);
    return null;
  }

  public S register(S job) {
    cleanupExpiredJobs();
    jobs.put(job.getJobId(), job);
    activeJobsByPc.put(job.getPcId(), job.getJobId());
    return job;
  }

  public S get(Long pcId, String jobId, Supplier<? extends RuntimeException> notFoundSupplier) {
    cleanupExpiredJobs();
    S job = jobs.get(jobId);
    if (job == null || !Objects.equals(job.getPcId(), pcId)) {
      throw notFoundSupplier.get();
    }
    return job;
  }

  public void clearActive(S job) {
    activeJobsByPc.remove(job.getPcId(), job.getJobId());
  }

  private void cleanupExpiredJobs() {
    long cutoffMillis = System.currentTimeMillis() - retentionMillis;
    jobs.values().removeIf(job -> job.isExpired(cutoffMillis));
  }
}
