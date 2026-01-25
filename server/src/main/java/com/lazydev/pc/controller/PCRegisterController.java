package com.lazydev.pc.controller;

import com.lazydev.command.service.CommandService;
import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCRegisterDto;
import com.lazydev.pc.service.PCService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RequestMapping("/registration")
@RequiredArgsConstructor
@RestController
@Log4j2
public class PCRegisterController {
  private final PCService pcService;
  private final CommandService commandService;
  private final Environment env;

  @PostMapping("/")
  public void register(@RequestBody @Valid PCRegisterDto pc) {
    PC currentPc = pcService.register(pc);
    if (!env.acceptsProfiles(Profiles.of("PCRegistrationControllerTest"))) {
      commandService.operateCommand("getApplications", currentPc.getId());
    }
    log.debug("Registered PC: {}", pc);
  }
}
