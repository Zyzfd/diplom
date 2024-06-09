package com.lazydev.pc.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.repository.MacNotFoundException;
import com.lazydev.pc.repository.PCNotFoundException;
import com.lazydev.pc.repository.PCRepository;
import com.lazydev.util.validation.ValidatorUtil;

import jakarta.transaction.Transactional;

@Service
public class PCService {
  private final PCRepository pcRepository;
  private final ValidatorUtil validatorUtil;

  public PCService(PCRepository pcRepository,
      ValidatorUtil validatorUtil) {
    this.pcRepository = pcRepository;
    this.validatorUtil = validatorUtil;
  }

  @Transactional
  public List<PC> findAllPCs() {
    return pcRepository.findAll();
  }

  @Transactional
  public PC findByMac(String mac) {
    return pcRepository.findOneByMacIgnoreCase(mac).orElseThrow(() -> new MacNotFoundException(mac));
  }

  @Transactional
  public PC findById(Long id) {
    return pcRepository.findById(id).orElseThrow(() -> new PCNotFoundException(id));
  }

  @Transactional
  public List<PC> findAvaliblePCs() {
    return pcRepository.findAvaliblePCs();
  }

  @Transactional
  public PC createPC(PC pc) {
    validatorUtil.validate(pc);
    return pcRepository.save(pc);
  }

  @Transactional
  public PC updatePC(PC pc) {
    final PC newPc = findById(pc.getId());
    if (StringUtils.hasText(pc.getName())) {
      newPc.setName(pc.getName());
    }
    if (StringUtils.hasText(pc.getIp())) {
      newPc.setIp(pc.getIp());
    }
    if (StringUtils.hasText(pc.getMac())) {
      newPc.setMac(pc.getMac());
    }
    newPc.setAlive(pc.getAlive());
    validatorUtil.validate(pc);
    return pcRepository.save(pc);
  }

  @Transactional
  public PC setPCAliveness(Long pcId, Boolean alive) {
    final PC pc = findById(pcId);
    pc.setAlive(alive);
    validatorUtil.validate(pc);
    return pcRepository.save(pc);
  }
}
