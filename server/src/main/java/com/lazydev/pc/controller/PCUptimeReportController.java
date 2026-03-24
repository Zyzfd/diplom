package com.lazydev.pc.controller;

import com.lazydev.pc.model.PCUptimeReportDto;
import com.lazydev.pc.service.PCUptimeReportService;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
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

  @GetMapping("/uptime/group/{pcGroupId}")
  public PCUptimeReportDto getUptimeByGroup(
      @PathVariable Long pcGroupId,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateFrom,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateTo) {
    log.debug("Build PC uptime report for group {} from {} to {}", pcGroupId, dateFrom, dateTo);
    return pcUptimeReportService.buildForPcGroup(pcGroupId, dateFrom, dateTo);
  }
}
