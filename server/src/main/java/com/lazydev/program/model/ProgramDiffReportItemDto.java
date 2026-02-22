package com.lazydev.program.model;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
public class ProgramDiffReportItemDto {
  @Getter
  private String name;

  @Getter
  private String installSource;

  @Getter
  private Boolean installedOnAllPcs;

  @Getter
  private Boolean sameVersionOnInstalledPcs;

  @Getter
  private Boolean identicalAcrossGroup;

  @Getter
  private Integer installedPcCount;

  @Getter
  private Integer missingPcCount;

  @Getter
  private List<Long> missingPcIds;

  @Getter
  private Boolean versionOrderDetermined;

  @Getter
  private String oldestVersion;

  @Getter
  private String newestVersion;

  @Getter
  private List<ProgramDiffReportVersionDto> versions;
}
