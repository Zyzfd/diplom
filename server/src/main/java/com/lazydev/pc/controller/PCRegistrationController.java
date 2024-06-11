package com.lazydev.pc.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCRegisterDto;
import com.lazydev.pc.service.PCService;

import jakarta.validation.Valid;

@RequestMapping("/registration")
@RestController
public class PCRegistrationController {
  private final PCService pcService;

  public PCRegistrationController(PCService pcService) {
    this.pcService = pcService;
  }

  @PostMapping("/")
  public void register(@RequestBody @Valid PCRegisterDto pc) {
    pcService.register(new PC(pc.getName(), pc.getIp(), pc.getMac(), pc.getOs(), pc.getAlive()));
  }
}
