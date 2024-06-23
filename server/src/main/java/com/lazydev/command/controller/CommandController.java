package com.lazydev.command.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.lazydev.command.service.CommandService;

import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;

@RequestMapping("/command")
@RestController
@RequiredArgsConstructor
@Log4j2
public class CommandController {
  private final CommandService commandService;

  @GetMapping(value = "/", produces = "application/json")
  public String getCommand(@RequestParam String command, @RequestParam Long pcId) {
    log.debug("Operate command {} to PC: {}", command, pcId);
    return commandService.operateCommand(command, pcId);
  }

  @GetMapping(value = "/custom", produces = "application/json")
  public String getCustomCommand(@RequestParam String command, @RequestParam Long pcId, @RequestParam Long userId) {
    log.debug("Operate custom command {} to PC: {}", command, pcId);
    return commandService.operateCustomCommand(command, pcId, userId);
  }
}
