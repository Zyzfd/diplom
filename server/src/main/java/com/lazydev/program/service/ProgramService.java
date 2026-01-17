package com.lazydev.program.service;

import com.lazydev.pc.model.PC;
import com.lazydev.program.model.Program;
import com.lazydev.program.repository.ProgramNotFoundException;
import com.lazydev.program.repository.ProgramRepository;
import com.lazydev.util.validation.ValidatorUtil;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@Log4j2
@RequiredArgsConstructor
public class ProgramService {
    private final ProgramRepository programRepository;
    private final ValidatorUtil validatorUtil;

    @Transactional
    public Program createProgram(Program program) {
        validatorUtil.validate(program);
        return programRepository.save(program);
    }

    @Transactional
    public Program findById(Long id) {
        return programRepository.findById(id).orElseThrow(() -> new ProgramNotFoundException(id));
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
        validatorUtil.validate(program);
        return programRepository.save(program);
    }
}
