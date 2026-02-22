package com.lazydev.program.model;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
public class ProgramDiffReportVersionDto {
  @Getter
  private String version;

  @Getter
  private Integer pcCount;

  @Getter
  private List<Long> pcIds;

  @Getter
  private String position;
}
