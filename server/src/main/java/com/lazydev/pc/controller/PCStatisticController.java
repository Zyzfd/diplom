package com.lazydev.pc.controller;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCAlivenessDto;
import com.lazydev.pc.model.PCGroup;
import com.lazydev.pc.service.PCService;
import java.util.Date;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RequestMapping("/statistic")
@RequiredArgsConstructor
@RestController
@Log4j2
public class PCStatisticController {
  private final PCService pcService;

  @GetMapping("/")
  public List<PC> getAllPCs() {
    log.info("Return all PCs");
    return pcService.findAllPCs();
  }

  @GetMapping("/groups")
  public List<PCGroup> getAllPCsByGroups() {
    log.info("Return all PCs by groups");
    return pcService.findAllPCsByGroups();
  }

  @GetMapping("/{id}")
  @DateTimeFormat(pattern = "dd-MM-yyyy")
  public PC getPc(@PathVariable Long id) {
    log.debug("Return PC: {}", id);
    return pcService.findById(id);
  }

  @GetMapping("/register")
  public List<PC> getRegisterStatistic(
      @RequestParam @DateTimeFormat(pattern = "dd-MM-yyyy") Date dateFrom,
      @RequestParam @DateTimeFormat(pattern = "dd-MM-yyyy") Date dateTo) {
    log.debug("Return register statistic from {} to {}", dateFrom, dateTo);
    return pcService.getRegisterStatistic(dateFrom, dateTo);
  }

  @GetMapping("/alive")
  public List<PCAlivenessDto> getAlivenessStatistic(
      @RequestParam @DateTimeFormat(pattern = "dd-MM-yyyy") Date dateFrom,
      @RequestParam @DateTimeFormat(pattern = "dd-MM-yyyy") Date dateTo) {
    log.debug("Return alive statistic from {} to {}", dateFrom, dateTo);
    return pcService.getAlivenessStatistic(dateFrom, dateTo);
  }
}
