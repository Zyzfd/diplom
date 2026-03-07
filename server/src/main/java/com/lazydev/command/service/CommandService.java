package com.lazydev.command.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lazydev.os.OS;
import com.lazydev.os.OSFactory;
import com.lazydev.pc.model.PC;
import com.lazydev.pc.service.PCService;
import com.lazydev.program.model.ProgramUpsertDto;
import com.lazydev.program.service.ProgramService;
import jakarta.transaction.Transactional;
import java.util.List;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

@Service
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

  private String sendCommnd(String command, String host, Long userId) {
    String url = "http://" + host + ":9876/command?cmd=" + command + "&user="
        + userId;
    return this.restTemplate.getForObject(url, String.class);
  }

  @Transactional
  public String operateCommand(String command, Long pcId) {
    final PC pc = pcService.findById(pcId);
    OSFactory factory = new OSFactory();
    OS os = factory.getOS(pc.getOs().toLowerCase());
    boolean isGetApplications = false;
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
    String url = "http://" + pc.getIp() + ":9876/command?cmd={command}";
    String result = this.restTemplate.getForObject(url, String.class, command);
    if (isGetApplications) {
      upsertProgramsFromResult(pcId, result);
    }
    if (pcService.findById(pcId).getIsUpdate()) {
      pcService.setPCIsUpdate(pcId, false);
    }
    return result;
  }

  @Transactional
  public String operateCustomCommand(String command, Long pcId, Long userId) {
    final PC pc = pcService.findById(pcId);
    return sendCommnd(command, pc.getIp(), userId);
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
      }
    } catch (Exception e) {
      // do not fail command flow on parse error
      // logging kept minimal to avoid log spam with large outputs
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
