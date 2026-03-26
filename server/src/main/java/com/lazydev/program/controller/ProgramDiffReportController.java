package com.lazydev.program.controller;

import com.lazydev.program.model.ProgramDiffReportDto;
import com.lazydev.program.service.ProgramDiffReportService;
import com.lazydev.program.service.ProgramDiffReportXlsxService;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RequestMapping("/program/report")
@RestController
@RequiredArgsConstructor
@Log4j2
public class ProgramDiffReportController {
  private final ProgramDiffReportService programDiffReportService;
  private final ProgramDiffReportXlsxService programDiffReportXlsxService;

  @GetMapping("/group/{pcGroupId}")
  public ProgramDiffReportDto getDiffByGroup(@PathVariable Long pcGroupId) {
    log.debug("Build program diff report for group {}", pcGroupId);
    return programDiffReportService.buildForPcGroup(pcGroupId);
  }

  @GetMapping("/group/{pcGroupId}/xlsx")
  public ResponseEntity<byte[]> downloadDiffByGroup(
      @PathVariable Long pcGroupId,
      @RequestParam(required = false) String search,
      @RequestParam(required = false, defaultValue = "all") String statusFilter) {
    log.debug("Export program diff report for group {} to xlsx", pcGroupId);
    byte[] data = programDiffReportXlsxService.exportByGroup(pcGroupId, search, statusFilter);
    String filename = "program-report-group-" + pcGroupId + ".xlsx";
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
            .filename(filename, StandardCharsets.UTF_8)
            .build()
            .toString())
        .contentType(MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
        .body(data);
  }
}
