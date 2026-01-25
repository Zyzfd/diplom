package com.lazydev.program.controller;

import com.lazydev.program.model.Program;
import com.lazydev.program.model.ProgramUpsertDto;
import com.lazydev.program.service.ProgramService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RequestMapping("/pc")
@RestController
@RequiredArgsConstructor
@Log4j2
public class ProgramController {
  private final ProgramService programService;

  @GetMapping("/{pcId}/programs")
  public List<Program> getPrograms(@PathVariable Long pcId) {
    log.debug("Get programs for PC: {}", pcId);
    return programService.getProgramsForPc(pcId);
  }

  @PostMapping("/{pcId}/programs")
  public List<Program> upsertPrograms(@PathVariable Long pcId,
      @RequestBody @Valid List<ProgramUpsertDto> programs) {
    log.debug("Upsert programs for PC: {}", pcId);
    return programService.upsertProgramsForPc(pcId, programs);
  }
}
