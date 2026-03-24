package com.lazydev.pc.controller;

import com.lazydev.pc.model.PCUptimeReportDto;
import com.lazydev.pc.service.PCUptimeReportService;
import com.lazydev.pc.service.PCUptimeReportXlsxService;
import java.time.LocalDateTime;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RequestMapping("/pc/report")
@RestController
@RequiredArgsConstructor
@Log4j2
public class PCUptimeReportController {
  private final PCUptimeReportService pcUptimeReportService;
  private final PCUptimeReportXlsxService pcUptimeReportXlsxService;

  @GetMapping("/uptime/group/{pcGroupId}")
  public PCUptimeReportDto getUptimeByGroup(
      @PathVariable Long pcGroupId,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateFrom,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateTo) {
    log.debug("Build PC uptime report for group {} from {} to {}", pcGroupId, dateFrom, dateTo);
    return pcUptimeReportService.buildForPcGroup(pcGroupId, dateFrom, dateTo);
  }

  @GetMapping("/uptime/group/{pcGroupId}/xlsx")
  public ResponseEntity<byte[]> downloadUptimeByGroup(
      @PathVariable Long pcGroupId,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateFrom,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateTo) {
    log.debug("Export PC uptime report for group {} from {} to {} to xlsx", pcGroupId, dateFrom, dateTo);
    byte[] data = pcUptimeReportXlsxService.exportByGroup(pcGroupId, dateFrom, dateTo);
    String filename = "pc-uptime-report-group-" + pcGroupId + ".xlsx";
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
