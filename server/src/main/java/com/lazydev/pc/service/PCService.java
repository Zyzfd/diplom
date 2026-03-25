package com.lazydev.pc.service;

import com.lazydev.pc.model.*;
import com.lazydev.pc.repository.*;
import com.lazydev.provisioning.repository.EnrollmentTokenInvalidException;
import com.lazydev.provisioning.service.EnrollmentTokenService;
import com.lazydev.program.repository.ProgramRepository;
import com.lazydev.softwareinstall.repository.SoftwareInstallTargetJobRepository;
import com.lazydev.user.service.UserService;
import com.lazydev.util.validation.ValidatorUtil;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@Log4j2
@RequiredArgsConstructor
public class PCService {

  private final PCRepository pcRepository;
  private final PCRegistrationRepository pcRegistrationRepository;
  private final PCGroupRepository pcGroupRepository;
  private final ProgramRepository programRepository;
  private final SoftwareInstallTargetJobRepository softwareInstallTargetJobRepository;
  private final EnrollmentTokenService enrollmentTokenService;
  private final UserService userService;
  private final ValidatorUtil validatorUtil;

  static volatile Boolean findingAlive = true;

  @Transactional
  public List<PC> findAllPCs() {
    return pcRepository.findAll();
  }

  @Transactional
  public PC findByMac(String mac) {
    return pcRepository.findOneByMacIgnoreCase(mac)
        .orElseThrow(() -> new MacNotFoundException(mac));
  }

  @Transactional
  public PC findById(Long id) {
    return pcRepository.findById(id)
        .orElseThrow(() -> new PCNotFoundException(id));
  }

  @Transactional
  public List<PC> findAvaliblePCs() {
    return pcRepository.findAvaliblePCs();
  }

  @Transactional
  public List<PCGroup> findAllPCsByGroups() {
    return pcGroupRepository.findAll();
  }

  @Transactional
  public PCGroup findGroupById(Long groupId) {
    return pcGroupRepository.findById(groupId)
        .orElseThrow(() -> new PCGroupNotFoundException(groupId));
  }

  @Transactional
  public PC createPC(PC pc) {
    pc.setRegistrationDate(new Date());

    // String url =
    // "https://mail.remote-administration.zyzf.space/send-message";
    // RestTemplate restTemplate = new RestTemplate();
    //
    // HttpHeaders headers = new HttpHeaders();
    // headers.setContentType(MediaType.APPLICATION_JSON);
    // String requestBody = "{\"name\": \"" + pc.getName() + "\", \"emails\":
    // [";
    //
    // List<User> users = userService.getUsersByNotify(true);
    // for (int i = 0; i < users.size(); i++) {
    // requestBody += "\"" + users.get(i).getEmail() + "\"";
    // if (i < users.size() - 1) {
    // requestBody += ",";
    // }
    // }
    // requestBody += "]}";
    //
    // log.debug(requestBody);
    // HttpEntity<String> requestEntity = new HttpEntity<>(requestBody,
    // headers);
    // ResponseEntity<String> response = restTemplate.exchange(url,
    // HttpMethod.POST,
    // requestEntity, String.class);
    //
    // if (response.getStatusCode() == HttpStatus.OK) {
    // System.out.println("Request Successful");
    // log.debug("Sended email for new registered PC");
    // } else {
    // System.out.println("Request Failed");
    // log.debug("Email didn't sended properly for new registered PC");
    // }

    validatorUtil.validate(pc);
    PC saved = pcRepository.save(pc);
    log.info("PC created: id={}, name={}, ip={}, mac={}, os={}, group={}",
        saved.getId(),
        saved.getName(),
        saved.getIp(),
        saved.getMac(),
        saved.getOs(),
        saved.getPcGroup() == null ? null : saved.getPcGroup().getName());
    return saved;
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
    validatorUtil.validate(newPc);
    PC saved = pcRepository.save(newPc);
    log.info("PC updated: id={}, name={}, ip={}, mac={}, alive={}",
        saved.getId(), saved.getName(), saved.getIp(), saved.getMac(), saved.getAlive());
    return saved;
  }

  @Transactional
  public PC setPCAliveness(Long pcId, Boolean alive) {
    final PC pc = findById(pcId);
    pc.setAlive(alive);
    validatorUtil.validate(pc);
    PC saved = pcRepository.save(pc);
    log.info("PC aliveness changed: id={}, name={}, alive={}",
        saved.getId(), saved.getName(), saved.getAlive());
    return saved;
  }

  @Transactional
  public PC setPCIsUpdate(Long pcId, Boolean isUpdate) {
    final PC pc = findById(pcId);
    pc.setIsUpdate(isUpdate);
    validatorUtil.validate(pc);
    PC saved = pcRepository.save(pc);
    log.info("PC update flag changed: id={}, name={}, isUpdate={}",
        saved.getId(), saved.getName(), saved.getIsUpdate());
    return saved;
  }

  @Transactional
  public PC updateWolSettings(Long pcId, String broadcastIp, Integer wolPort) {
    final PC pc = findById(pcId);
    if (StringUtils.hasText(broadcastIp)) {
      pc.setBroadcastIp(broadcastIp);
    }
    if (wolPort != null) {
      pc.setWolPort(wolPort);
    }
    validatorUtil.validate(pc);
    PC saved = pcRepository.save(pc);
    log.info("PC WOL settings updated: id={}, name={}, broadcastIp={}, wolPort={}",
        saved.getId(), saved.getName(), saved.getBroadcastIp(), saved.getWolPort());
    return saved;
  }

  @Transactional
  public PC updateMetadata(Long pcId, String name, Long pcGroupId, String pcGroupName) {
    final PC pc = findById(pcId);
    final PCGroup pcGroup = resolveMetadataGroup(pcGroupId, pcGroupName);

    pc.setName(name == null ? null : name.trim());
    pc.setPcGroup(pcGroup);

    validatorUtil.validate(pc);
    PC saved = pcRepository.save(pc);
    log.info("PC metadata updated: id={}, name={}, group={}",
        saved.getId(),
        saved.getName(),
        saved.getPcGroup() == null ? null : saved.getPcGroup().getName());
    return saved;
  }

  private PCGroup resolveMetadataGroup(Long pcGroupId, String pcGroupName) {
    if (pcGroupId != null) {
      return findGroupById(pcGroupId);
    }
    return findOrCreateGroupByName(pcGroupName);
  }

  private PCGroup findOrCreateGroupByName(String groupName) {
    String normalizedGroupName = groupName == null ? null : groupName.trim();
    if (!StringUtils.hasText(normalizedGroupName)) {
      throw new IllegalArgumentException("PC group name is required");
    }

    return pcGroupRepository.findByNameIgnoreCase(normalizedGroupName)
        .orElseGet(() -> {
          PCGroup pcGroup = new PCGroup(normalizedGroupName);
          validatorUtil.validate(pcGroup);
          return pcGroupRepository.save(pcGroup);
        });
  }

  @Transactional
  public List<PC> getRegisterStatistic(Date dateFrom, Date dateTo) {
    return pcRepository.findPCsByRegisterDate(dateFrom, dateTo);
  }

  @Transactional
  public List<PCAlivenessDto> getAlivenessStatistic(Date dateFrom,
      Date dateTo) {
    List<PC> pcs = findAllPCs();
    List<PCRegistration> pcRegistrations = pcRegistrationRepository
        .findPCRegistrationsByDate(dateFrom, dateTo);
    List<PCAlivenessDto> pcAlivenessDtos = new ArrayList<PCAlivenessDto>();

    pcs.forEach((pc) -> {
      findingAlive = true;
      List<PCRegistration> firstRegister = new ArrayList<PCRegistration>();
      List<PCRegistration> lastRegister = new ArrayList<PCRegistration>();

      pcRegistrations.forEach((pcRegistration) -> {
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
        Instant firstTime = firstRegister.get(i).getDateTime()
            .atZone(ZoneId.systemDefault()).toInstant();
        Instant lastTime;
        if (i < lastRegister.size()) {
          lastTime = lastRegister.get(i).getDateTime()
              .atZone(ZoneId.systemDefault()).toInstant();
          pcAlivenessDto.setAliveTime(pcAlivenessDto.getAliveTime()
              + ((lastTime.getEpochSecond() - firstTime.getEpochSecond())
                  / 60));
        } else {
          pcRegistrations.forEach((pcRegistration) -> {
            if (pc.getId() == pcRegistration.getPc().getId()) {
              if (pcRegistration.getAlive()) {
                lastRegister.add(pcRegistration);
              }
            }
          });
          lastTime = lastRegister.getLast().getDateTime()
              .atZone(ZoneId.systemDefault()).toInstant();
          pcAlivenessDto.setAliveTime(pcAlivenessDto.getAliveTime()
              + ((lastTime.getEpochSecond() - firstTime.getEpochSecond()) / 60)
              + 15);
        }
      }
      pcAlivenessDtos.add(pcAlivenessDto);
    });

    return pcAlivenessDtos;
  }

  @Transactional
  public PC register(PCRegisterDto pcRegisterDto) {
    PC currentPc;
    Optional<PC> currentPcOpt = pcRepository
        .findOneByMacIgnoreCase(pcRegisterDto.getMac());
    String resolvedPcGroupName;
    try {
      resolvedPcGroupName = enrollmentTokenService
          .resolvePcGroupNameAndConsumeIfToken(pcRegisterDto.getPcGroup());
    } catch (EnrollmentTokenInvalidException e) {
      if (currentPcOpt.isPresent()) {
        resolvedPcGroupName = currentPcOpt.get().getPcGroup().getName();
        log.warn("PC registration used fallback group because enrollment token was invalid: mac={}, existingGroup={}",
            pcRegisterDto.getMac(), resolvedPcGroupName);
      } else {
        throw e;
      }
    }
    PCGroup currentPcGroup = findOrCreateGroupByName(resolvedPcGroupName);
    if (currentPcOpt.isEmpty()) {
      currentPc = createPC(new PC(pcRegisterDto.getName(),
          pcRegisterDto.getIp(), pcRegisterDto.getMac(), pcRegisterDto.getOs(),
          true, currentPcGroup));
    } else {
      currentPc = currentPcOpt.get();
      updatePC(new PC(currentPc.getId(), pcRegisterDto.getName(),
          pcRegisterDto.getIp(), pcRegisterDto.getMac(), pcRegisterDto.getOs(),
          true, currentPc.getRegistrationDate(), currentPc.getIsUpdate(),
          currentPcGroup));
    }
    String broadcastIp = StringUtils.hasText(pcRegisterDto.getBroadcastIp())
        ? pcRegisterDto.getBroadcastIp()
        : "255.255.255.255";
    Integer wolPort = pcRegisterDto.getWolPort() != null
        ? pcRegisterDto.getWolPort()
        : 9;
    Integer clientPort = resolveRegisteredClientPort(currentPcOpt, pcRegisterDto.getClientPort());
    currentPc.setBroadcastIp(broadcastIp);
    currentPc.setWolPort(wolPort);
    currentPc.setClientPort(clientPort);
    if (StringUtils.hasText(pcRegisterDto.getClientVersion())) {
      currentPc.setClientVersion(pcRegisterDto.getClientVersion().trim());
    }
    validatorUtil.validate(currentPc);
    currentPc = pcRepository.save(currentPc);
    PCRegistration pcRegistration = new PCRegistration(currentPc,
        LocalDateTime.now(), true);
    validatorUtil.validate(pcRegistration);
    pcRegistrationRepository.save(pcRegistration);
    log.info("PC registered: id={}, name={}, ip={}, clientPort={}, mac={}, group={}, clientVersion={}, existingPc={}",
        currentPc.getId(),
        currentPc.getName(),
        currentPc.getIp(),
        currentPc.getClientPort(),
        currentPc.getMac(),
        currentPc.getPcGroup() == null ? null : currentPc.getPcGroup().getName(),
        currentPc.getClientVersion(),
        currentPcOpt.isPresent());
    return currentPc;
  }

  private Integer resolveRegisteredClientPort(Optional<PC> currentPcOpt, Integer requestedClientPort) {
    if (requestedClientPort != null) {
      return requestedClientPort;
    }
    if (currentPcOpt.isPresent() && currentPcOpt.get().getClientPort() != null) {
      return currentPcOpt.get().getClientPort();
    }
    return PCClientEndpointResolver.DEFAULT_CLIENT_PORT;
  }

  @Transactional
  public void updateClientPort(Long pcId, Integer clientPort) {
    if (clientPort == null || clientPort < 1 || clientPort > 65535) {
      return;
    }
    PC pc = findById(pcId);
    if (java.util.Objects.equals(pc.getClientPort(), clientPort)) {
      return;
    }
    pc.setClientPort(clientPort);
    validatorUtil.validate(pc);
    pcRepository.save(pc);
    log.info("PC client port updated: id={}, name={}, ip={}, clientPort={}",
        pc.getId(), pc.getName(), pc.getIp(), pc.getClientPort());
  }

  @Transactional
  public void unregister(Long pcId) {
    setPCAliveness(pcId, false);
    PC pc = findById(pcId);
    PCRegistration pcRegistration = new PCRegistration(pc, LocalDateTime.now(),
        false);
    validatorUtil.validate(pcRegistration);
    pcRegistrationRepository.save(pcRegistration);
    log.info("PC unregistered: id={}, name={}, ip={}", pc.getId(), pc.getName(), pc.getIp());
  }

  @Transactional
  public void deletePC(Long pcId) {
    PC pc = findById(pcId);
    softwareInstallTargetJobRepository.deleteByPcId(pcId);
    programRepository.deleteByPcId(pcId);
    pcRegistrationRepository.deleteByPcId(pcId);
    pcRepository.deleteById(pcId);
    log.info("PC deleted: id={}, name={}, ip={}, mac={}",
        pc.getId(), pc.getName(), pc.getIp(), pc.getMac());
  }

  @Transactional
  public void deleteGroup(Long groupId) {
    PCGroup group = findGroupById(groupId);
    List<PC> pcs = pcRepository.findByPcGroup_IdOrderByName(groupId);
    List<Long> pcIds = pcs.stream()
        .map(PC::getId)
        .toList();

    for (Long pcId : pcIds) {
      deletePC(pcId);
    }

    pcGroupRepository.delete(group);
    log.info("PC group deleted: id={}, name={}, deletedPcs={}",
        group.getId(), group.getName(), pcIds.size());
  }
}
