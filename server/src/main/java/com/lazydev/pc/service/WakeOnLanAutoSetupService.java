package com.lazydev.pc.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lazydev.os.OS;
import com.lazydev.os.OSFactory;
import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCWolAutoSetupResultDto;
import com.lazydev.pc.model.PCWolDto;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Log4j2
public class WakeOnLanAutoSetupService {
  private static final String DEFAULT_BROADCAST_IP = "255.255.255.255";
  private static final int DEFAULT_WOL_PORT = 9;

  private final PCService pcService;
  private final PCClientRequestService pcClientRequestService;
  private final ObjectMapper objectMapper;

  @Transactional
  public PCWolAutoSetupResultDto autoConfigure(Long pcId, PCWolDto request) {
    PC pc = pcService.findById(pcId);
    if (!Boolean.TRUE.equals(pc.getAlive())) {
      throw new IllegalStateException("Для автоматической настройки Wake-on-LAN ПК должен быть онлайн");
    }

    OS os = new OSFactory().getOS(pc.getOs().toLowerCase());
    String commandResponse = pcClientRequestService.executeCommand(pc,
        os.autoConfigureWakeOnLanCommand(), null);
    String commandResult = extractCommandResult(commandResponse);

    String broadcastIp = firstNonBlank(
        request == null ? null : request.getBroadcastIp(),
        pc.getBroadcastIp(),
        DEFAULT_BROADCAST_IP);
    Integer wolPort = firstNonNull(
        request == null ? null : request.getWolPort(),
        pc.getWolPort(),
        DEFAULT_WOL_PORT);

    PC updated = pcService.updateWolSettings(pcId, broadcastIp, wolPort);
    String message = "Wake-on-LAN настроен на хосте, а адрес и порт для magic packet сохранены. "
        + "Для пробуждения из полного отключения также нужна поддержка BIOS/UEFI и сетевой карты.";

    log.info("Automatic Wake-on-LAN setup completed: pcId={}, name={}, os={}, broadcastIp={}, wolPort={}",
        updated.getId(), updated.getName(), updated.getOs(), updated.getBroadcastIp(),
        updated.getWolPort());
    return new PCWolAutoSetupResultDto(
        message,
        commandResult,
        updated.getBroadcastIp(),
        updated.getWolPort());
  }

  private String extractCommandResult(String responseBody) {
    if (!StringUtils.hasText(responseBody)) {
      return "";
    }
    try {
      JsonNode root = objectMapper.readTree(responseBody);
      JsonNode result = root.get("result");
      if (result != null && !result.isNull()) {
        return result.isTextual() ? result.asText() : result.toString();
      }
      JsonNode error = root.get("error");
      if (error != null && !error.isNull()) {
        return error.isTextual() ? error.asText() : error.toString();
      }
    } catch (Exception ignored) {
      // fallback to raw response
    }
    return responseBody;
  }

  private String firstNonBlank(String... values) {
    if (values == null) {
      return null;
    }
    for (String value : values) {
      if (StringUtils.hasText(value)) {
        return value.trim();
      }
    }
    return null;
  }

  @SafeVarargs
  private <T> T firstNonNull(T... values) {
    if (values == null) {
      return null;
    }
    for (T value : values) {
      if (value != null) {
        return value;
      }
    }
    return null;
  }
}
