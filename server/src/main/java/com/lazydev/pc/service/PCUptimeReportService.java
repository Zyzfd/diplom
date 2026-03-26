package com.lazydev.pc.service;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCGroup;
import com.lazydev.pc.model.PCRegistration;
import com.lazydev.pc.model.PCUptimeIntervalDto;
import com.lazydev.pc.model.PCUptimeReportDto;
import com.lazydev.pc.model.PCUptimeReportPcDto;
import com.lazydev.pc.repository.PCGroupNotFoundException;
import com.lazydev.pc.repository.PCGroupRepository;
import com.lazydev.pc.repository.PCRegistrationRepository;
import com.lazydev.pc.repository.PCRepository;
import jakarta.transaction.Transactional;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PCUptimeReportService {
  private final PCGroupRepository pcGroupRepository;
  private final PCRepository pcRepository;
  private final PCRegistrationRepository pcRegistrationRepository;

  @Value("${healthcheck.fixed-rate-ms:900000}")
  private long registrationHeartbeatIntervalMs;

  @Transactional
  public PCUptimeReportDto buildForPcGroup(Long pcGroupId, LocalDateTime dateFrom,
      LocalDateTime dateTo) {
    if (dateFrom == null || dateTo == null) {
      throw new IllegalArgumentException("dateFrom and dateTo are required");
    }
    if (!dateTo.isAfter(dateFrom)) {
      throw new IllegalArgumentException("dateTo must be after dateFrom");
    }

    PCGroup pcGroup = pcGroupRepository.findById(pcGroupId)
        .orElseThrow(() -> new PCGroupNotFoundException(pcGroupId));
    List<PC> pcs = pcRepository.findByPcGroup_IdOrderByName(pcGroupId);

    LocalDateTime lookupFrom = dateFrom.minus(registrationHeartbeatInterval());
    List<PCRegistration> registrations = pcRegistrationRepository
        .findByPcGroupIdAndDateTimeBetweenOrderByPcIdAscDateTimeAsc(
            pcGroupId, lookupFrom, dateTo);

    Map<Long, List<PCRegistration>> registrationsByPcId = new HashMap<>();
    for (PCRegistration registration : registrations) {
      registrationsByPcId
          .computeIfAbsent(registration.getPc().getId(), key -> new ArrayList<>())
          .add(registration);
    }

    List<PCUptimeReportPcDto> pcReports = new ArrayList<>();
    long totalAliveMinutes = 0;
    int pcsWithActivityCount = 0;

    for (PC pc : pcs) {
      List<UptimeInterval> rawIntervals = buildRawIntervals(
          registrationsByPcId.getOrDefault(pc.getId(), List.of()));
      List<PCUptimeIntervalDto> clippedIntervals = new ArrayList<>();
      long pcAliveMinutes = 0;
      LocalDateTime firstSeenAt = null;
      LocalDateTime lastSeenAt = null;

      for (UptimeInterval interval : rawIntervals) {
        LocalDateTime clippedStart = interval.startedAt().isBefore(dateFrom)
            ? dateFrom
            : interval.startedAt();
        LocalDateTime clippedEnd = interval.endedAt().isAfter(dateTo)
            ? dateTo
            : interval.endedAt();
        if (!clippedEnd.isAfter(clippedStart)) {
          continue;
        }
        long aliveMinutes = Duration.between(clippedStart, clippedEnd).toMinutes();
        clippedIntervals.add(new PCUptimeIntervalDto(clippedStart, clippedEnd, aliveMinutes));
        pcAliveMinutes += aliveMinutes;
        if (firstSeenAt == null || clippedStart.isBefore(firstSeenAt)) {
          firstSeenAt = clippedStart;
        }
        if (lastSeenAt == null || clippedEnd.isAfter(lastSeenAt)) {
          lastSeenAt = clippedEnd;
        }
      }

      if (!clippedIntervals.isEmpty()) {
        pcsWithActivityCount++;
      }
      totalAliveMinutes += pcAliveMinutes;
      pcReports.add(new PCUptimeReportPcDto(
          pc.getId(),
          pc.getName(),
          pc.getIp(),
          pc.getOs(),
          pc.getAlive(),
          pcAliveMinutes,
          clippedIntervals.size(),
          firstSeenAt,
          lastSeenAt,
          clippedIntervals));
    }

    return new PCUptimeReportDto(
        pcGroupId,
        pcGroup.getName(),
        dateFrom,
        dateTo,
        pcs.size(),
        pcsWithActivityCount,
        totalAliveMinutes,
        pcReports);
  }

  private List<UptimeInterval> buildRawIntervals(List<PCRegistration> registrations) {
    List<UptimeInterval> intervals = new ArrayList<>();
    LocalDateTime currentStart = null;
    LocalDateTime currentEnd = null;

    for (PCRegistration registration : registrations) {
      LocalDateTime eventTime = registration.getDateTime();
      if (Boolean.TRUE.equals(registration.getAlive())) {
        LocalDateTime nextExpectedCheck = eventTime.plus(registrationHeartbeatInterval());
        if (currentStart == null) {
          currentStart = eventTime;
          currentEnd = nextExpectedCheck;
          continue;
        }
        if (!eventTime.isAfter(currentEnd)) {
          if (nextExpectedCheck.isAfter(currentEnd)) {
            currentEnd = nextExpectedCheck;
          }
          continue;
        }
        if (currentEnd.isAfter(currentStart)) {
          intervals.add(new UptimeInterval(currentStart, currentEnd));
        }
        currentStart = eventTime;
        currentEnd = nextExpectedCheck;
        continue;
      }

      if (currentStart == null) {
        continue;
      }
      if (eventTime.isBefore(currentEnd)) {
        currentEnd = eventTime;
      }
      if (currentEnd.isAfter(currentStart)) {
        intervals.add(new UptimeInterval(currentStart, currentEnd));
      }
      currentStart = null;
      currentEnd = null;
    }

    if (currentStart != null && currentEnd != null && currentEnd.isAfter(currentStart)) {
      intervals.add(new UptimeInterval(currentStart, currentEnd));
    }
    return intervals;
  }

  private record UptimeInterval(LocalDateTime startedAt, LocalDateTime endedAt) {
  }

  private Duration registrationHeartbeatInterval() {
    return Duration.ofMillis(registrationHeartbeatIntervalMs);
  }
}
