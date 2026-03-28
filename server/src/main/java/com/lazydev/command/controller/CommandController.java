package com.lazydev.command.controller;

import com.lazydev.auth.filter.AdminApiAuthFilter;
import com.lazydev.auth.model.AuthenticatedUser;
import com.lazydev.command.model.PCCommandBatchDto;
import com.lazydev.command.model.PCCustomCommandBatchDto;
import com.lazydev.command.service.CommandService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RequestMapping("/command")
@RestController
@RequiredArgsConstructor
@Log4j2
public class CommandController {
  private final CommandService commandService;

  @GetMapping(value = "/", produces = "application/json")
  public String getCommand(@RequestParam String command,
      @RequestParam Long pcId) {
    log.debug("Operate command {} to PC: {}", command, pcId);
    return commandService.operateCommand(command, pcId);
  }

  @PostMapping(value = "/batch", produces = "application/json")
  public void getCommandForManyPcs(
      @RequestBody @Valid PCCommandBatchDto pcCommandBatchDto) {
    for (Long pcId : pcCommandBatchDto.getPcIds()) {
      log.debug("Operate command {} to PC: {}", pcCommandBatchDto.getCommand(),
          pcId);
      commandService.operateCommand(pcCommandBatchDto.getCommand(), pcId);
    }
  }

  @GetMapping(value = "/custom", produces = "application/json")
  public String getCustomCommand(@RequestParam String command,
      @RequestParam Long pcId,
      @RequestAttribute(AdminApiAuthFilter.AUTHENTICATED_USER_ATTRIBUTE)
      AuthenticatedUser authenticatedUser) {
    log.debug("Operate custom command {} to PC: {}", command, pcId);
    return commandService.operateCustomCommand(command, pcId, authenticatedUser.id());
  }

  @PostMapping(value = "/batch/custom", produces = "application/json")
  public void getCustomCommandForManyPcs(
      @RequestBody @Valid PCCustomCommandBatchDto pcCustomCommandBatchDto,
      @RequestAttribute(AdminApiAuthFilter.AUTHENTICATED_USER_ATTRIBUTE)
      AuthenticatedUser authenticatedUser) {
    for (Long pcId : pcCustomCommandBatchDto.getPcIds()) {
      log.debug("Operate custom command {} to PC: {}",
          pcCustomCommandBatchDto.getCommand(), pcId);
      commandService.operateCustomCommand(pcCustomCommandBatchDto.getCommand(),
          pcId, authenticatedUser.id());
    }
  }
}
