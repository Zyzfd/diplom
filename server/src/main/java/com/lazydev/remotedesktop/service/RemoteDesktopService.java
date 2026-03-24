package com.lazydev.remotedesktop.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.lazydev.os.OS;
import com.lazydev.os.OSFactory;
import com.lazydev.pc.model.PC;
import com.lazydev.pc.repository.PCRepository;
import com.lazydev.pc.service.PCClientRequestService;
import com.lazydev.pc.service.PCService;
import com.lazydev.provisioning.service.SecretCryptoService;
import com.lazydev.remotedesktop.model.RemoteDesktopAutoSetupRequestDto;
import com.lazydev.remotedesktop.model.RemoteDesktopAutoSetupResultDto;
import com.lazydev.remotedesktop.model.RemoteDesktopLaunchDto;
import com.lazydev.remotedesktop.model.RemoteDesktopProtocol;
import com.lazydev.remotedesktop.model.RemoteDesktopSettingsDto;
import com.lazydev.remotedesktop.model.RemoteDesktopSettingsUpdateDto;
import com.lazydev.util.validation.ValidatorUtil;
import jakarta.transaction.Transactional;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Log4j2
public class RemoteDesktopService {
  private static final String CIPHER_ALGORITHM = "AES/CBC/PKCS5Padding";
  private static final String HMAC_ALGORITHM = "HmacSHA256";
  private static final String HMAC_KEY_TYPE = "HmacSHA256";
  private static final String AES_KEY_TYPE = "AES";
  private static final String LAUNCH_BASE_PATH = "/guacamole/";
  private static final byte[] ZERO_IV = new byte[16];
  private static final String GENERATED_PASSWORD_ALPHABET =
      "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";
  private static final SecureRandom RANDOM = new SecureRandom();

  private final PCService pcService;
  private final PCRepository pcRepository;
  private final ValidatorUtil validatorUtil;
  private final SecretCryptoService secretCryptoService;
  private final ObjectMapper objectMapper;
  private final PCClientRequestService pcClientRequestService;

  @Value("${remote.desktop.enabled:false}")
  private boolean enabled;

  @Value("${remote.desktop.json-secret-key:}")
  private String jsonSecretKey;

  @Value("${remote.desktop.session-ttl-sec:300}")
  private long sessionTtlSec;

  @Transactional
  public RemoteDesktopSettingsDto getSettings(Long pcId) {
    return toSettingsDto(pcService.findById(pcId));
  }

  @Transactional
  public RemoteDesktopSettingsDto updateSettings(Long pcId,
      RemoteDesktopSettingsUpdateDto request) {
    PC pc = pcService.findById(pcId);
    RemoteDesktopProtocol protocol = resolveRequestedProtocol(pc, request);

    pc.setRemoteDesktopEnabled(Boolean.TRUE.equals(request.getEnabled()));
    pc.setRemoteDesktopProtocol(protocol);
    pc.setRemoteDesktopHost(normalizeHost(request.getHost(), pc.getIp()));
    pc.setRemoteDesktopPort(request.getPort() == null ? defaultPort(protocol) : request.getPort());

    if (protocol == RemoteDesktopProtocol.RDP) {
      pc.setRemoteDesktopUsername(normalize(request.getUsername()));
      pc.setRemoteDesktopDomain(normalize(request.getDomain()));
      pc.setRemoteDesktopReadOnly(false);
    } else if (protocol == RemoteDesktopProtocol.SSH) {
      pc.setRemoteDesktopUsername(normalize(request.getUsername()));
      pc.setRemoteDesktopDomain(null);
      pc.setRemoteDesktopReadOnly(false);
    } else {
      pc.setRemoteDesktopUsername(null);
      pc.setRemoteDesktopDomain(null);
      pc.setRemoteDesktopReadOnly(Boolean.TRUE.equals(request.getReadOnly()));
    }

    if (Boolean.TRUE.equals(request.getClearPassword())) {
      pc.setRemoteDesktopEncryptedPassword(null);
    }
    String password = normalize(request.getPassword());
    if (password != null) {
      pc.setRemoteDesktopEncryptedPassword(secretCryptoService.encrypt(password));
    }

    validateSettings(pc, protocol);
    validatorUtil.validate(pc);
    PC saved = pcRepository.save(pc);
    log.info("Remote desktop settings updated: pcId={}, name={}, enabled={}, protocol={}, host={}, port={}",
        saved.getId(),
        saved.getName(),
        saved.getRemoteDesktopEnabled(),
        protocol,
        resolvedHost(saved),
        saved.getRemoteDesktopPort() == null ? defaultPort(protocol) : saved.getRemoteDesktopPort());
    return toSettingsDto(saved);
  }

  @Transactional
  public RemoteDesktopLaunchDto createLaunch(Long pcId) {
    ensureFeatureEnabled();

    PC pc = pcService.findById(pcId);
    RemoteDesktopProtocol protocol = resolveProtocol(pc);
    if (!Boolean.TRUE.equals(pc.getRemoteDesktopEnabled())) {
      throw new RemoteDesktopException("Remote desktop is disabled for PC #" + pcId);
    }

    validateSettings(pc, protocol);
    String password = decryptPassword(pc);
    long expiresAtMillis = System.currentTimeMillis() + (Math.max(sessionTtlSec, 30) * 1000L);
    String authData = buildEncryptedAuthData(pc, protocol, password, expiresAtMillis);
    String launchUrl = LAUNCH_BASE_PATH + "?data="
        + URLEncoder.encode(authData, StandardCharsets.UTF_8);

    log.info("Remote desktop launch created: pcId={}, name={}, protocol={}, host={}, port={}, expiresAt={}",
        pc.getId(),
        pc.getName(),
        protocol,
        resolvedHost(pc),
        pc.getRemoteDesktopPort() == null ? defaultPort(protocol) : pc.getRemoteDesktopPort(),
        new Date(expiresAtMillis));
    return new RemoteDesktopLaunchDto(launchUrl, authData, new Date(expiresAtMillis), protocol);
  }

  @Transactional
  public RemoteDesktopAutoSetupResultDto autoConfigure(Long pcId,
      RemoteDesktopAutoSetupRequestDto request) {
    PC pc = pcService.findById(pcId);
    RemoteDesktopProtocol protocol = defaultProtocolForPc(pc);
    OS os = new OSFactory().getOS(pc.getOs().toLowerCase());

    String providedPassword = normalize(request.getPassword());
    boolean clearPasswordRequested = Boolean.TRUE.equals(request.getClearPassword());
    boolean hasStoredPassword = !clearPasswordRequested
        && StringUtils.hasText(pc.getRemoteDesktopEncryptedPassword());
    String effectivePassword = providedPassword;
    boolean generatedPassword = false;

    if (!StringUtils.hasText(effectivePassword) && protocol == RemoteDesktopProtocol.VNC) {
      if (hasStoredPassword) {
        effectivePassword = decryptPassword(pc);
      } else {
        effectivePassword = generatePassword(16);
        generatedPassword = true;
      }
    }

    if (protocol == RemoteDesktopProtocol.RDP) {
      if (!StringUtils.hasText(resolvePreferredValue(request.getUsername(),
          pc.getRemoteDesktopUsername()))) {
        throw new RemoteDesktopException(
            "Для автоматической настройки RDP укажите username в форме удаленного доступа");
      }
      if (!StringUtils.hasText(providedPassword) && !hasStoredPassword) {
        throw new RemoteDesktopException(
            "Для автоматической настройки RDP укажите пароль в форме удаленного доступа");
      }
    }

    String setupCommand = protocol == RemoteDesktopProtocol.RDP
        ? os.autoConfigureRdpCommand()
        : os.autoConfigureVncCommand(effectivePassword);
    String commandResponse = pcClientRequestService.executeCommand(pc, setupCommand, null);
    String commandResult = extractCommandResult(commandResponse);

    RemoteDesktopSettingsUpdateDto updateRequest = new RemoteDesktopSettingsUpdateDto();
    updateRequest.setEnabled(true);
    updateRequest.setProtocol(protocol);
    updateRequest.setHost(resolvePreferredValue(request.getHost(), pc.getRemoteDesktopHost()));
    updateRequest.setPort(firstNonNull(request.getPort(), pc.getRemoteDesktopPort(), defaultPort(protocol)));
    updateRequest.setUsername(protocol == RemoteDesktopProtocol.RDP
        ? resolvePreferredValue(request.getUsername(), pc.getRemoteDesktopUsername())
        : null);
    updateRequest.setDomain(protocol == RemoteDesktopProtocol.RDP
        ? resolvePreferredValue(request.getDomain(), pc.getRemoteDesktopDomain())
        : null);
    updateRequest.setReadOnly(protocol == RemoteDesktopProtocol.VNC
        ? firstNonNull(request.getReadOnly(), pc.getRemoteDesktopReadOnly(), false)
        : false);
    updateRequest.setClearPassword(false);
    updateRequest.setPassword(providedPassword != null ? providedPassword
        : generatedPassword ? effectivePassword : null);

    RemoteDesktopSettingsDto settings = updateSettings(pcId, updateRequest);
    String message = protocol == RemoteDesktopProtocol.RDP
        ? "RDP на Windows настроен, профиль удаленного доступа сохранен."
        : generatedPassword
            ? "VNC для X11 на Linux настроен, профиль сохранен с новым паролем."
            : "VNC для X11 на Linux настроен, профиль удаленного доступа сохранен.";

    return new RemoteDesktopAutoSetupResultDto(protocol, message, commandResult, settings);
  }

  private void ensureFeatureEnabled() {
    if (!enabled) {
      throw new RemoteDesktopException(
          "Remote desktop feature is disabled. Set REMOTE_DESKTOP_ENABLED=true");
    }
    if (!StringUtils.hasText(jsonSecretKey)) {
      throw new RemoteDesktopException(
          "REMOTE_DESKTOP_JSON_SECRET_KEY is not configured");
    }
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

  private void validateSettings(PC pc, RemoteDesktopProtocol protocol) {
    if (!Boolean.TRUE.equals(pc.getRemoteDesktopEnabled())) {
      return;
    }

    String host = resolvedHost(pc);
    if (!StringUtils.hasText(host)) {
      throw new RemoteDesktopException("Remote desktop host is empty");
    }

    if (protocol == RemoteDesktopProtocol.RDP || protocol == RemoteDesktopProtocol.SSH) {
      if (!StringUtils.hasText(pc.getRemoteDesktopUsername())) {
        throw new RemoteDesktopException(protocol.name() + " username is required");
      }
      if (!StringUtils.hasText(pc.getRemoteDesktopEncryptedPassword())) {
        throw new RemoteDesktopException(protocol.name() + " password is required");
      }
      return;
    }

    if (!StringUtils.hasText(pc.getRemoteDesktopEncryptedPassword())) {
      throw new RemoteDesktopException("VNC password is required");
    }
  }

  private RemoteDesktopSettingsDto toSettingsDto(PC pc) {
    RemoteDesktopProtocol protocol = resolveProtocol(pc);
    Integer port = pc.getRemoteDesktopPort() == null
        ? defaultPort(protocol)
        : pc.getRemoteDesktopPort();
    return new RemoteDesktopSettingsDto(
        pc.getId(),
        Boolean.TRUE.equals(pc.getRemoteDesktopEnabled()),
        protocol,
        normalize(pc.getRemoteDesktopHost()),
        resolvedHost(pc),
        port,
        normalize(pc.getRemoteDesktopUsername()),
        normalize(pc.getRemoteDesktopDomain()),
        protocol == RemoteDesktopProtocol.VNC && Boolean.TRUE.equals(pc.getRemoteDesktopReadOnly()),
        StringUtils.hasText(pc.getRemoteDesktopEncryptedPassword()));
  }

  private RemoteDesktopProtocol resolveProtocol(PC pc) {
    if (pc.getRemoteDesktopProtocol() != null) {
      return pc.getRemoteDesktopProtocol();
    }
    return defaultProtocolForPc(pc);
  }

  private RemoteDesktopProtocol resolveRequestedProtocol(PC pc,
      RemoteDesktopSettingsUpdateDto request) {
    if (request.getProtocol() != null) {
      return request.getProtocol();
    }
    return resolveProtocol(pc);
  }

  private RemoteDesktopProtocol defaultProtocolForPc(PC pc) {
    String os = pc.getOs() == null ? "" : pc.getOs().toLowerCase();
    if (os.contains("windows")) {
      return RemoteDesktopProtocol.RDP;
    }
    return RemoteDesktopProtocol.VNC;
  }

  private Integer defaultPort(RemoteDesktopProtocol protocol) {
    return switch (protocol) {
      case RDP -> 3389;
      case SSH -> 22;
      case VNC -> 5900;
    };
  }

  private String resolvePreferredValue(String requested, String current) {
    String normalizedRequested = normalize(requested);
    return normalizedRequested != null ? normalizedRequested : normalize(current);
  }

  @SafeVarargs
  private final <T> T firstNonNull(T... values) {
    for (T value : values) {
      if (value != null) {
        return value;
      }
    }
    return null;
  }

  private String resolvedHost(PC pc) {
    String configured = normalize(pc.getRemoteDesktopHost());
    return configured != null ? configured : pc.getIp();
  }

  private String normalizeHost(String host, String pcIp) {
    String normalized = normalize(host);
    if (normalized != null && normalized.equals(pcIp)) {
      return null;
    }
    return normalized;
  }

  private String normalize(String value) {
    if (!StringUtils.hasText(value)) {
      return null;
    }
    return value.trim();
  }

  private String decryptPassword(PC pc) {
    if (!StringUtils.hasText(pc.getRemoteDesktopEncryptedPassword())) {
      return null;
    }
    return secretCryptoService.decrypt(pc.getRemoteDesktopEncryptedPassword());
  }

  private String generatePassword(int length) {
    StringBuilder password = new StringBuilder(length);
    for (int i = 0; i < length; i++) {
      int index = RANDOM.nextInt(GENERATED_PASSWORD_ALPHABET.length());
      password.append(GENERATED_PASSWORD_ALPHABET.charAt(index));
    }
    return password.toString();
  }

  private String buildEncryptedAuthData(PC pc, RemoteDesktopProtocol protocol,
      String password, long expiresAtMillis) {
    try {
      Map<String, Object> root = new LinkedHashMap<>();
      root.put("username", "pc-" + pc.getId() + "-" + expiresAtMillis);
      root.put("expires", expiresAtMillis);

      Map<String, Object> connection = new LinkedHashMap<>();
      connection.put("protocol", protocol.name().toLowerCase());
      connection.put("parameters", buildConnectionParameters(pc, protocol, password));

      Map<String, Object> connections = new LinkedHashMap<>();
      connections.put(pc.getName(), connection);
      root.put("connections", connections);

      byte[] jsonBytes = objectMapper.writeValueAsBytes(root);
      byte[] key = resolveJsonSecretKey();
      byte[] signedBytes = prependHmac(jsonBytes, key);

      Cipher cipher = Cipher.getInstance(CIPHER_ALGORITHM);
      cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, AES_KEY_TYPE),
          new IvParameterSpec(ZERO_IV));
      return java.util.Base64.getEncoder().encodeToString(cipher.doFinal(signedBytes));
    } catch (RemoteDesktopException e) {
      throw e;
    } catch (Exception e) {
      throw new RemoteDesktopException("Failed to create remote desktop launch payload", e);
    }
  }

  private Map<String, String> buildConnectionParameters(PC pc,
      RemoteDesktopProtocol protocol,
      String password) {
    Map<String, String> parameters = new LinkedHashMap<>();
    parameters.put("hostname", resolvedHost(pc));
    parameters.put("port", String.valueOf(
        pc.getRemoteDesktopPort() == null ? defaultPort(protocol) : pc.getRemoteDesktopPort()));

    if (protocol == RemoteDesktopProtocol.RDP) {
      parameters.put("username", pc.getRemoteDesktopUsername());
      parameters.put("password", password);
      parameters.put("security", "any");
      parameters.put("ignore-cert", "true");
      if (StringUtils.hasText(pc.getRemoteDesktopDomain())) {
        parameters.put("domain", pc.getRemoteDesktopDomain().trim());
      }
      return parameters;
    }

    if (protocol == RemoteDesktopProtocol.SSH) {
      parameters.put("username", pc.getRemoteDesktopUsername());
      parameters.put("password", password);
      parameters.put("color-scheme", "green-black");
      parameters.put("font-size", "14");
      parameters.put("enable-sftp", "true");
      return parameters;
    }

    parameters.put("password", password);
    if (Boolean.TRUE.equals(pc.getRemoteDesktopReadOnly())) {
      parameters.put("read-only", "true");
    }
    return parameters;
  }

  private byte[] prependHmac(byte[] jsonBytes, byte[] key) throws Exception {
    Mac mac = Mac.getInstance(HMAC_ALGORITHM);
    mac.init(new SecretKeySpec(key, HMAC_KEY_TYPE));
    byte[] signature = mac.doFinal(jsonBytes);
    byte[] result = Arrays.copyOf(signature, signature.length + jsonBytes.length);
    System.arraycopy(jsonBytes, 0, result, signature.length, jsonBytes.length);
    return result;
  }

  private byte[] resolveJsonSecretKey() {
    String normalized = jsonSecretKey.trim();
    if (normalized.matches("(?i)^[0-9a-f]{32}$")) {
      return hexToBytes(normalized);
    }
    byte[] raw = normalized.getBytes(StandardCharsets.UTF_8);
    if (raw.length == 16 || raw.length == 24 || raw.length == 32) {
      return raw;
    }
    throw new RemoteDesktopException(
        "REMOTE_DESKTOP_JSON_SECRET_KEY must be 32 hex chars or 16/24/32-byte text");
  }

  private byte[] hexToBytes(String value) {
    byte[] result = new byte[value.length() / 2];
    for (int i = 0; i < value.length(); i += 2) {
      result[i / 2] = (byte) Integer.parseInt(value.substring(i, i + 2), 16);
    }
    return result;
  }
}
