package com.lazydev.pc.controller;

import java.sql.Date;
import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCAlivenessDto;
import com.lazydev.pc.service.PCService;

@RequestMapping("/statistic")
@RestController
public class PCStatisticController {
  private final PCService pcService;

  public PCStatisticController(PCService pcService) {
    this.pcService = pcService;
  }

  @GetMapping("/")
  public List<PC> getAllPCs() {
    return pcService.findAllPCs();
  }

  @GetMapping("/register")
  public List<PC> getRegisterStatistic(@RequestParam Date dateFrom,
      @RequestParam Date dateTo) {
    return pcService.getRegisterStatistic(dateFrom, dateTo);
  }

  @GetMapping("/alive")
  public List<PCAlivenessDto> getAlivenessStatistic(@RequestParam Date dateFrom,
      @RequestParam Date dateTo) {
    return pcService.getAlivenessStatistic(dateFrom, dateTo);
  }
}
