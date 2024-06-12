package com.lazydev.command.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.lazydev.command.service.CommandService;

@RequestMapping("/command")
@RestController
public class CommandController {
  private final CommandService commandService;

  public CommandController(CommandService commandService) {
    this.commandService = commandService;
  }

  @GetMapping("/")
  public String getCommand(@RequestParam String command, @RequestParam Long pcId, @RequestParam Long userId) {
    return commandService.operateCommand(command, pcId, userId);
  }

  @GetMapping("/custom")
  public String getCustomCommand(@RequestParam String command, @RequestParam Long pcId, @RequestParam Long userId) {
    return commandService.operateCustomCommand(command, pcId, userId);
  }
}
