package com.lazydev.pc.controller;

import java.util.Date;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCAlivenessDto;
import com.lazydev.pc.service.PCService;

import lombok.RequiredArgsConstructor;

@RequestMapping("/statistic")
@RequiredArgsConstructor
@RestController
public class PCStatisticController {
  private final PCService pcService;

  @GetMapping("/")
  public List<PC> getAllPCs() {
    return pcService.findAllPCs();
  }

  @GetMapping("/{id}")
  @DateTimeFormat(pattern = "dd-MM-yyyy")
  public PC getPc(@PathVariable Long id) {
    return pcService.findById(id);
  }

  @GetMapping("/register")
  public List<PC> getRegisterStatistic(@RequestParam @DateTimeFormat(pattern = "dd-MM-yyyy") Date dateFrom,
      @RequestParam @DateTimeFormat(pattern = "dd-MM-yyyy") Date dateTo) {
    return pcService.getRegisterStatistic(dateFrom, dateTo);
  }

  @GetMapping("/alive")
  public List<PCAlivenessDto> getAlivenessStatistic(@RequestParam @DateTimeFormat(pattern = "dd-MM-yyyy") Date dateFrom,
      @RequestParam @DateTimeFormat(pattern = "dd-MM-yyyy") Date dateTo) {
    return pcService.getAlivenessStatistic(dateFrom, dateTo);
  }
}
