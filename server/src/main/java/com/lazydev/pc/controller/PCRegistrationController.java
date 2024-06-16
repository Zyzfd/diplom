package com.lazydev.pc.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.lazydev.pc.model.PCRegisterDto;
import com.lazydev.pc.service.PCService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;

@RequestMapping("/registration")
@RequiredArgsConstructor
@RestController
@Log4j2
public class PCRegistrationController {
  private final PCService pcService;

  @PostMapping("/")
  public void register(@RequestBody @Valid PCRegisterDto pc) {
    pcService.register(pc);
    log.debug("Registered PC: {}", pc);
  }
}
