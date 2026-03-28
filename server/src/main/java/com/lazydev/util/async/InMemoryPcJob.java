package com.lazydev.util.async;

public interface InMemoryPcJob<D> {
  String getJobId();

  Long getPcId();

  boolean isFinished();

  boolean isExpired(long cutoffMillis);

  D toDto();
}
