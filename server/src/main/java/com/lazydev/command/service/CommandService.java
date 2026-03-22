package com.lazydev.command.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lazydev.os.OS;
import com.lazydev.os.OSFactory;
import com.lazydev.pc.model.PC;
import com.lazydev.pc.service.PCClientEndpointResolver;
import com.lazydev.pc.service.PCService;
import com.lazydev.program.model.ProgramUpsertDto;
import com.lazydev.program.service.ProgramService;
import jakarta.transaction.Transactional;
import java.net.URI;
import java.util.List;
import lombok.extern.log4j.Log4j2;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

@Service
@Log4j2
public class CommandService {

  private final PCService pcService;
  private final RestTemplate restTemplate;
  private final ProgramService programService;
  private final ObjectMapper objectMapper;

  public CommandService(PCService pcService,
      RestTemplateBuilder restTemplateBuilder, ProgramService programService,
      ObjectMapper objectMapper) {
    this.pcService = pcService;
    this.restTemplate = restTemplateBuilder.build();
    this.programService = programService;
    this.objectMapper = objectMapper;
  }

  static URI buildCommandUri(PC pc, String command, Long userId) {
    return PCClientEndpointResolver.buildCommandUri(pc, command, userId);
  }

  private String sendCommnd(String command, PC pc, Long userId) {
    return this.restTemplate.getForObject(buildCommandUri(pc, command, userId),
        String.class);
  }

  @Transactional
  public String operateCommand(String command, Long pcId) {
    String requestedCommand = command;
    final PC pc = pcService.findById(pcId);
    OSFactory factory = new OSFactory();
    OS os = factory.getOS(pc.getOs().toLowerCase());
    boolean isGetApplications = false;
    log.info("PC command requested: pcId={}, name={}, ip={}, clientPort={}, command={}",
        pcId, pc.getName(), pc.getIp(), PCClientEndpointResolver.resolveClientPort(pc),
        requestedCommand);
    switch (command) {
    case "update":
      pcService.setPCIsUpdate(pcId, true);
      command = os.updateCommand();
      break;
    case "poweroff":
      command = os.poweroffCommand();
      break;
    case "reboot":
      command = os.rebootCommand();
      break;
    case "getApplications":
      command = os.getApplicationsCommand();
      isGetApplications = true;
      break;
    default:
      throw new IllegalArgumentException("Wrong command type:" + command);
    }
    String result;
    try {
      result = this.restTemplate.getForObject(buildCommandUri(pc, command, null),
          String.class);
    } catch (Exception e) {
      log.error("PC command failed: pcId={}, name={}, ip={}, command={}",
          pcId, pc.getName(), pc.getIp(), requestedCommand, e);
      throw e;
    }
    if (isGetApplications) {
      upsertProgramsFromResult(pcId, result);
    }
    if (pcService.findById(pcId).getIsUpdate()) {
      pcService.setPCIsUpdate(pcId, false);
    }
    log.info("PC command completed: pcId={}, name={}, command={}, responseLength={}",
        pcId, pc.getName(), requestedCommand, result == null ? 0 : result.length());
    return result;
  }

  @Transactional
  public String operateCustomCommand(String command, Long pcId, Long userId) {
    final PC pc = pcService.findById(pcId);
    log.info("PC custom command requested: pcId={}, name={}, ip={}, userId={}, commandLength={}",
        pcId, pc.getName(), pc.getIp(), userId, command == null ? 0 : command.length());
    try {
      String result = sendCommnd(command, pc, userId);
      log.info("PC custom command completed: pcId={}, name={}, userId={}, responseLength={}",
          pcId, pc.getName(), userId, result == null ? 0 : result.length());
      return result;
    } catch (Exception e) {
      log.error("PC custom command failed: pcId={}, name={}, ip={}, userId={}",
          pcId, pc.getName(), pc.getIp(), userId, e);
      throw e;
    }
  }

  private void upsertProgramsFromResult(Long pcId, String responseBody) {
    if (!StringUtils.hasText(responseBody)) {
      return;
    }
    try {
      JsonNode root = objectMapper.readTree(responseBody);
      JsonNode resultNode = root.get("result");
      if (resultNode == null || resultNode.isNull()) {
        return;
      }
      String resultText = resultNode.isTextual() ? resultNode.asText()
          : resultNode.toString();
      if (!StringUtils.hasText(resultText)) {
        return;
      }
      List<ProgramUpsertDto> programs = parseProgramsJson(resultText);
      if (programs != null && !programs.isEmpty()) {
        programService.upsertProgramsForPc(pcId, programs);
        log.info("Applications payload parsed: pcId={}, programs={}", pcId, programs.size());
      }
    } catch (Exception e) {
      log.warn("Failed to parse applications payload: pcId={}, responseLength={}",
          pcId, responseBody.length(), e);
    }
  }

  private List<ProgramUpsertDto> parseProgramsJson(String resultText)
      throws Exception {
    try {
      return objectMapper.readValue(resultText,
          new TypeReference<List<ProgramUpsertDto>>() {
          });
    } catch (Exception primary) {
      int start = resultText.indexOf('[');
      int end = resultText.lastIndexOf(']');
      if (start >= 0 && end > start) {
        String slice = resultText.substring(start, end + 1);
        return objectMapper.readValue(slice,
            new TypeReference<List<ProgramUpsertDto>>() {
            });
      }
      throw primary;
    }
  }
}
