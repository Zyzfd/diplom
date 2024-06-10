package com.lazydev.pc.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.service.PCService;

@RequestMapping("/registration")
@RestController
public class PCRegistrationController {
  private final PCService pcService;

  public PCRegistrationController(PCService pcService) {
    this.pcService = pcService;
  }

  @GetMapping("/")
  public void register(PC pc) {
    pcService.register(pc);
  }
}
