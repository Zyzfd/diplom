package com.lazydev.pc.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
public class PCUptimeReportPcDto {
  @Getter
  private Long pcId;

  @Getter
  private String pcName;

  @Getter
  private String ip;

  @Getter
  private String os;

  @Getter
  private Boolean currentlyAlive;

  @Getter
  private Long totalAliveMinutes;

  @Getter
  private Integer intervalCount;

  @Getter
  @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
  private LocalDateTime firstSeenAt;

  @Getter
  @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
  private LocalDateTime lastSeenAt;

  @Getter
  private List<PCUptimeIntervalDto> intervals;
}
