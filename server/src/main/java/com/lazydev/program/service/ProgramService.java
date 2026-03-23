package com.lazydev.program.service;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.service.PCService;
import com.lazydev.program.model.Program;
import com.lazydev.program.model.ProgramUpsertDto;
import com.lazydev.program.repository.ProgramNotFoundException;
import com.lazydev.program.repository.ProgramRepository;
import com.lazydev.util.validation.ValidatorUtil;
import jakarta.transaction.Transactional;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@Log4j2
@RequiredArgsConstructor
public class ProgramService {
  private static final int PROGRAM_FIELD_MAX_LENGTH = 64;

  private final ProgramRepository programRepository;
  private final PCService pcService;
  private final ValidatorUtil validatorUtil;

  @Transactional
  public Program createProgram(Program program) {
    validatorUtil.validate(program);
    Program saved = programRepository.save(program);
    log.info("Program created: id={}, pcId={}, name={}, version={}",
        saved.getId(),
        saved.getPc() == null ? null : saved.getPc().getId(),
        saved.getName(),
        saved.getVersion());
    return saved;
  }

  @Transactional
  public Program findById(Long id) {
    return programRepository.findById(id)
        .orElseThrow(() -> new ProgramNotFoundException(id));
  }

  @Transactional
  public Program updateProgram(Program program) {
    final Program newProgram = findById(program.getId());
    if (StringUtils.hasText(program.getName())) {
      newProgram.setName(program.getName());
    }
    if (StringUtils.hasText(program.getVersion())) {
      newProgram.setVersion(program.getVersion());
    }
    if (StringUtils.hasText(program.getInstallSource())) {
      newProgram.setInstallSource(program.getInstallSource());
    }
    if (program.getPc() != null) {
      newProgram.setPc(program.getPc());
    }
    validatorUtil.validate(newProgram);
    Program saved = programRepository.save(newProgram);
    log.info("Program updated: id={}, pcId={}, name={}, version={}",
        saved.getId(),
        saved.getPc() == null ? null : saved.getPc().getId(),
        saved.getName(),
        saved.getVersion());
    return saved;
  }

  @Transactional
  public List<Program> upsertProgramsForPc(Long pcId,
      List<ProgramUpsertDto> programs) {
    PC pc = pcService.findById(pcId);
    int incomingCount = programs == null ? 0 : programs.size();
    log.info("Upserting programs for PC: pcId={}, name={}, incomingPrograms={}",
        pcId, pc.getName(), incomingCount);
    programRepository.deleteByPcId(pcId);

    List<Program> toSave = new ArrayList<>();
    for (ProgramUpsertDto dto : programs) {
      String name = normalizeProgramField(dto.getName());
      String version = normalizeProgramField(dto.getVersion());
      String installSource = normalizeProgramField(dto.getInstallSource());
      if (!StringUtils.hasText(name) || !StringUtils.hasText(version)
          || !StringUtils.hasText(installSource)) {
        log.warn("Skipping invalid program entry for PC: pcId={}, name={}, version={}, source={}",
            pcId, dto.getName(), dto.getVersion(), dto.getInstallSource());
        continue;
      }
      Program program = new Program(name, version, installSource, pc);
      validatorUtil.validate(program);
      toSave.add(program);
    }

    List<Program> saved = programRepository.saveAll(toSave);
    log.info("Programs upserted for PC: pcId={}, savedPrograms={}", pcId, saved.size());
    return saved;
  }

  @Transactional
  public List<Program> getProgramsForPc(Long pcId) {
    pcService.findById(pcId);
    return programRepository.findByPcId(pcId);
  }

  private String normalizeProgramField(String value) {
    if (!StringUtils.hasText(value)) {
      return null;
    }
    String normalized = value.trim();
    if (normalized.length() > PROGRAM_FIELD_MAX_LENGTH) {
      return normalized.substring(0, PROGRAM_FIELD_MAX_LENGTH);
    }
    return normalized;
  }
}
