package com.lazydev.program.model;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
public class ProgramDiffReportDto {
  @Getter
  private Long pcGroupId;

  @Getter
  private String pcGroupName;

  @Getter
  private Integer totalPcCount;

  @Getter
  private Integer totalProgramKeys;

  @Getter
  private Integer identicalProgramKeys;

  @Getter
  private Integer sameProgramDifferentVersionKeys;

  @Getter
  private Integer partiallyInstalledProgramKeys;

  @Getter
  private List<ProgramDiffReportPcDto> pcs;

  @Getter
  private List<ProgramDiffReportItemDto> programs;
}
