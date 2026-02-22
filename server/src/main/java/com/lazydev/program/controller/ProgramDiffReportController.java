package com.lazydev.program.controller;

import com.lazydev.program.model.ProgramDiffReportDto;
import com.lazydev.program.service.ProgramDiffReportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RequestMapping("/program/report")
@RestController
@RequiredArgsConstructor
@Log4j2
public class ProgramDiffReportController {
  private final ProgramDiffReportService programDiffReportService;

  @GetMapping("/group/{pcGroupId}")
  public ProgramDiffReportDto getDiffByGroup(@PathVariable Long pcGroupId) {
    log.debug("Build program diff report for group {}", pcGroupId);
    return programDiffReportService.buildForPcGroup(pcGroupId);
  }
}
