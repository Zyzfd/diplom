package com.lazydev.program.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
public class ProgramDiffReportPcDto {
  @Getter
  private Long id;

  @Getter
  private String name;

  @Getter
  private String ip;

  @Getter
  private String os;
}
