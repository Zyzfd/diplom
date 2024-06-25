package com.lazydev.pc.service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCAlivenessDto;
import com.lazydev.pc.model.PCRegisterDto;
import com.lazydev.pc.model.PCRegistration;
import com.lazydev.pc.repository.MacNotFoundException;
import com.lazydev.pc.repository.PCNotFoundException;
import com.lazydev.pc.repository.PCRegistrationRepository;
import com.lazydev.pc.repository.PCRepository;
import com.lazydev.util.validation.ValidatorUtil;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PCService {
  private final PCRepository pcRepository;
  private final PCRegistrationRepository pcRegistrationRepository;
  private final ValidatorUtil validatorUtil;

  static volatile Boolean findingAlive = true;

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
  public PC setPCIsUpdate(Long pcId, Boolean isUpdate) {
    final PC pc = findById(pcId);
    pc.setIsUpdate(isUpdate);
    validatorUtil.validate(pc);
    return pcRepository.save(pc);
  }

  @Transactional
  public List<PC> getRegisterStatistic(Date dateFrom, Date dateTo) {
    return pcRepository.findPCsByRegisterDate(dateFrom, dateTo);
  }

  @Transactional
  public List<PCAlivenessDto> getAlivenessStatistic(Date dateFrom, Date dateTo) {
    List<PC> pcs = findAllPCs();
    List<PCRegistration> pcRegistrations = pcRegistrationRepository.findPCRegistrationsByDate(dateFrom, dateTo);
    List<PCAlivenessDto> pcAlivenessDtos = new ArrayList<PCAlivenessDto>();

    pcs.forEach(pc -> {
      findingAlive = true;
      List<PCRegistration> firstRegister = new ArrayList<PCRegistration>();
      List<PCRegistration> lastRegister = new ArrayList<PCRegistration>();

      pcRegistrations.forEach(pcRegistration -> {
        if (pc.getId() == pcRegistration.getPc().getId()) {
          if (findingAlive) {
            if (pcRegistration.getAlive()) {
              firstRegister.add(pcRegistration);
              findingAlive = false;
            }
          } else {
            if (!pcRegistration.getAlive()) {
              lastRegister.add(pcRegistration);
              findingAlive = true;
            }
          }
        }
      });

      PCAlivenessDto pcAlivenessDto = new PCAlivenessDto(pc);
      for (int i = 0; i < firstRegister.size(); i++) {
        Instant firstTime = firstRegister.get(i).getDateTime().atZone(ZoneId.systemDefault()).toInstant();
        Instant lastTime;
        if (i < lastRegister.size()) {
          lastTime = lastRegister.get(i).getDateTime().atZone(ZoneId.systemDefault()).toInstant();
          pcAlivenessDto.setAliveTime(
              pcAlivenessDto.getAliveTime() + ((lastTime.getEpochSecond() - firstTime.getEpochSecond()) / 60));
        } else {
          pcRegistrations.forEach(pcRegistration -> {
            if (pc.getId() == pcRegistration.getPc().getId()) {
                if (pcRegistration.getAlive()) {
                  lastRegister.add(pcRegistration);
                }
            }
          });
          lastTime = lastRegister.getLast().getDateTime().atZone(ZoneId.systemDefault()).toInstant();
          pcAlivenessDto.setAliveTime(
              pcAlivenessDto.getAliveTime() + ((lastTime.getEpochSecond() - firstTime.getEpochSecond()) / 60) + 15);
        }

      }
      pcAlivenessDtos.add(pcAlivenessDto);
    });

    return pcAlivenessDtos;
  }

  @Transactional
  public void register(PCRegisterDto pcRegisterDto) {
    PC currentPc;
    Optional<PC> currentPcOpt = pcRepository.findOneByMacIgnoreCase(pcRegisterDto.getMac());
    if (currentPcOpt.isEmpty()) {
      currentPc = createPC(
          new PC(pcRegisterDto.getName(), pcRegisterDto.getIp(), pcRegisterDto.getMac(), pcRegisterDto.getOs(), true));
    } else {
      currentPc = currentPcOpt.get();
      updatePC(new PC(currentPc.getId(), pcRegisterDto.getName(), pcRegisterDto.getIp(), pcRegisterDto.getMac(),
          pcRegisterDto.getOs(), true, currentPc.getRegistrationDate(), currentPc.getIsUpdate()));
    }
    PCRegistration pcRegistration = new PCRegistration(currentPc, LocalDateTime.now(), true);
    validatorUtil.validate(pcRegistration);
    pcRegistrationRepository.save(pcRegistration);
  }

  @Transactional
  public void unregister(Long pcId) {
    setPCAliveness(pcId, false);
    PC pc = findById(pcId);
    PCRegistration pcRegistration = new PCRegistration(pc, LocalDateTime.now(), false);
    validatorUtil.validate(pcRegistration);
    pcRegistrationRepository.save(pcRegistration);
  }
}
