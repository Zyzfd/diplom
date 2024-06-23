package com.lazydev.command.service;

import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.lazydev.os.OS;
import com.lazydev.os.OSFactory;
import com.lazydev.pc.model.PC;
import com.lazydev.pc.service.PCService;

import jakarta.transaction.Transactional;

@Service
public class CommandService {
  private final PCService pcService;
  private final RestTemplate restTemplate;

  public CommandService(PCService pcService,
      RestTemplateBuilder restTemplateBuilder) {
    this.pcService = pcService;
    this.restTemplate = restTemplateBuilder.build();
  }

  private String sendCommnd(String command, String host, Long userId) {
    String url = "http://" + host + ":9876/command?cmd=" + command + "&user=" + userId;
    return this.restTemplate.getForObject(url, String.class);
  }

  @Transactional
  public String operateCommand(String command, Long pcId) {
    final PC pc = pcService.findById(pcId);
    OSFactory factory = new OSFactory();
    OS os = factory.getOS(pc.getOs().toLowerCase());
    switch (command) {
      case "update":
        pcService.setPCIsUpdate(pcId, true);
        command = os.updateCommand();
        break;
      case "poweroff":
        command = os.poweroffCommand();
        break;
      case "getApplications":
        command = os.getApplicationsCommand();
        break;
      default:
        throw new IllegalArgumentException("Wrong command type:" + command);
    }
    String url = "http://" + pc.getIp() + ":9876/command?cmd={command}";
    String result = this.restTemplate.getForObject(url, String.class, command);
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
}
