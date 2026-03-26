package com.lazydev.pc.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
public class PCUptimeReportDto {
  @Getter
  private Long pcGroupId;

  @Getter
  private String pcGroupName;

  @Getter
  @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
  private LocalDateTime dateFrom;

  @Getter
  @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
  private LocalDateTime dateTo;

  @Getter
  private Integer totalPcCount;

  @Getter
  private Integer pcsWithActivityCount;

  @Getter
  private Long totalAliveMinutes;

  @Getter
  private List<PCUptimeReportPcDto> pcs;
}
