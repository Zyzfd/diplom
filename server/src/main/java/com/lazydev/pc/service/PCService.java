package com.lazydev.pc.service;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCAlivenessDto;
import com.lazydev.pc.model.PCRegistration;
import com.lazydev.pc.repository.MacNotFoundException;
import com.lazydev.pc.repository.PCNotFoundException;
import com.lazydev.pc.repository.PCRegistrationRepository;
import com.lazydev.pc.repository.PCRepository;
import com.lazydev.util.validation.ValidatorUtil;

import jakarta.transaction.Transactional;

@Service
public class PCService {
  private final PCRepository pcRepository;
  private final PCRegistrationRepository pcRegistrationRepository;
  private final ValidatorUtil validatorUtil;

  public PCService(PCRepository pcRepository,
      PCRegistrationRepository pcRegistrationRepository,
      ValidatorUtil validatorUtil) {
    this.pcRepository = pcRepository;
    this.pcRegistrationRepository = pcRegistrationRepository;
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
    pc.setRegistrationDate(new Date());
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

  @Transactional
  public List<PC> getRegisterStatistic(Date dateFrom, Date dateTo) {
    return pcRegistrationRepository.findPCsByAliveDate(dateFrom, dateTo);
  }

  // TODO realise aliveness statistic
  @Transactional
  public List<PCAlivenessDto> getAlivenessStatistic(Date dateFrom, Date dateTo) {
    return pcRegistrationRepository.findPCsByAliveDate(dateFrom, dateTo).stream().map(PCAlivenessDto::new).toList();
  }

  @Transactional
  public void register(PC pc) {
    PC currentPc = pcRepository.findOneByMacIgnoreCase(pc.getMac()).orElse(createPC(pc));
    PCRegistration pcRegistration = new PCRegistration(currentPc, LocalDateTime.now(), true);
    validatorUtil.validate(pcRegistration);
    pcRegistrationRepository.save(pcRegistration);
  }
}
