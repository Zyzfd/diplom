package com.lazydev.remotedesktop.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.lazydev.os.OS;
import com.lazydev.os.OSFactory;
import com.lazydev.pc.model.PC;
import com.lazydev.pc.repository.PCRepository;
import com.lazydev.pc.service.PCClientRequestService;
import com.lazydev.pc.service.PCService;
import com.lazydev.provisioning.model.ProvisioningCredential;
import com.lazydev.provisioning.service.ProvisioningCredentialService;
import com.lazydev.provisioning.service.SecretCryptoService;
import com.lazydev.remotedesktop.model.RemoteDesktopAutoSetupRequestDto;
import com.lazydev.remotedesktop.model.RemoteDesktopAutoSetupResultDto;
import com.lazydev.remotedesktop.model.RemoteDesktopLaunchDto;
import com.lazydev.remotedesktop.model.RemoteDesktopProtocol;
import com.lazydev.remotedesktop.model.RemoteDesktopProtocolSettingsDto;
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
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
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

  private record RemoteDesktopProfileState(
      RemoteDesktopProtocol protocol,
      Boolean enabled,
      String host,
      Integer port,
      String username,
      String domain,
      String encryptedPassword,
      Long credentialId,
      Boolean readOnly) {
  }

  private record RemoteDesktopCredentialBinding(
      Long id,
      String name,
      String username,
      String password) {
  }

  private final PCService pcService;
  private final PCRepository pcRepository;
  private final ValidatorUtil validatorUtil;
  private final ProvisioningCredentialService provisioningCredentialService;
  private final SecretCryptoService secretCryptoService;
  private final ObjectMapper objectMapper;
  private final PCClientRequestService pcClientRequestService;

  public RemoteDesktopService(
      PCService pcService,
      PCRepository pcRepository,
      ValidatorUtil validatorUtil,
      SecretCryptoService secretCryptoService,
      ObjectMapper objectMapper,
      PCClientRequestService pcClientRequestService) {
    this(
        pcService,
        pcRepository,
        validatorUtil,
        null,
        secretCryptoService,
        objectMapper,
        pcClientRequestService);
  }

  @Autowired
  public RemoteDesktopService(
      PCService pcService,
      PCRepository pcRepository,
      ValidatorUtil validatorUtil,
      ProvisioningCredentialService provisioningCredentialService,
      SecretCryptoService secretCryptoService,
      ObjectMapper objectMapper,
      PCClientRequestService pcClientRequestService) {
    this.pcService = pcService;
    this.pcRepository = pcRepository;
    this.validatorUtil = validatorUtil;
    this.provisioningCredentialService = provisioningCredentialService;
    this.secretCryptoService = secretCryptoService;
    this.objectMapper = objectMapper;
    this.pcClientRequestService = pcClientRequestService;
  }

  @Value("${remote.desktop.enabled:false}")
  private boolean enabled;

  @Value("${remote.desktop.json-secret-key:}")
  private String jsonSecretKey;

  @Value("${remote.desktop.session-ttl-sec:300}")
  private long sessionTtlSec;

  @Transactional
  public RemoteDesktopSettingsDto getSettings(Long pcId) {
    PC pc = pcService.findById(pcId);
    migrateLegacyProfileIfNeeded(pc);
    return toSettingsDto(pc);
  }

  @Transactional
  public RemoteDesktopSettingsDto updateSettings(Long pcId,
      RemoteDesktopSettingsUpdateDto request) {
    PC pc = pcService.findById(pcId);
    migrateLegacyProfileIfNeeded(pc);
    RemoteDesktopProtocol protocol = resolveRequestedProtocol(pc, request);
    applyProfileUpdate(pc, protocol, request);
    pc.setRemoteDesktopProtocol(protocol);
    syncLegacyFields(pc, protocol);

    validateSettings(pc, protocol);
    validatorUtil.validate(pc);
    PC saved = pcRepository.save(pc);
    log.info("Remote desktop settings updated: pcId={}, name={}, enabled={}, protocol={}, host={}, port={}",
        saved.getId(),
        saved.getName(),
        getProfile(saved, protocol).enabled(),
        protocol,
        resolvedHost(saved, getProfile(saved, protocol)),
        resolvePort(getProfile(saved, protocol)));
    return toSettingsDto(saved);
  }

  @Transactional
  public RemoteDesktopLaunchDto createLaunch(Long pcId) {
    ensureFeatureEnabled();

    PC pc = pcService.findById(pcId);
    migrateLegacyProfileIfNeeded(pc);
    RemoteDesktopProtocol protocol = resolveProtocol(pc);
    RemoteDesktopProfileState profile = getProfile(pc, protocol);
    if (!Boolean.TRUE.equals(profile.enabled())) {
      throw new RemoteDesktopException("Remote desktop is disabled for PC #" + pcId);
    }

    validateSettings(pc, protocol);
    RemoteDesktopCredentialBinding credentialBinding = resolveCredentialBinding(profile);
    String password = resolvePassword(profile, credentialBinding);
    long expiresAtMillis = System.currentTimeMillis() + (Math.max(sessionTtlSec, 30) * 1000L);
    String authData = buildEncryptedAuthData(
        pc, profile, credentialBinding, password, expiresAtMillis);
    String launchUrl = LAUNCH_BASE_PATH + "?data="
        + URLEncoder.encode(authData, StandardCharsets.UTF_8);

    log.info("Remote desktop launch created: pcId={}, name={}, protocol={}, host={}, port={}, expiresAt={}",
        pc.getId(),
        pc.getName(),
        protocol,
        resolvedHost(pc, profile),
        resolvePort(profile),
        new Date(expiresAtMillis));
    return new RemoteDesktopLaunchDto(launchUrl, authData, new Date(expiresAtMillis), protocol);
  }

  @Transactional
  public RemoteDesktopAutoSetupResultDto autoConfigure(Long pcId,
      RemoteDesktopAutoSetupRequestDto request) {
    PC pc = pcService.findById(pcId);
    migrateLegacyProfileIfNeeded(pc);
    RemoteDesktopProtocol protocol = defaultProtocolForPc(pc);
    RemoteDesktopProfileState profile = getProfile(pc, protocol);
    OS os = new OSFactory().getOS(pc.getOs().toLowerCase());

    String providedPassword = normalize(request.getPassword());
    boolean clearPasswordRequested = Boolean.TRUE.equals(request.getClearPassword());
    Long credentialId = request.getCredentialId() != null
        ? request.getCredentialId()
        : profile.credentialId();
    RemoteDesktopCredentialBinding credentialBinding = resolveCredentialBinding(credentialId);
    boolean hasStoredPassword = !clearPasswordRequested
        && (credentialBinding != null || StringUtils.hasText(profile.encryptedPassword()));
    String effectivePassword = providedPassword;
    boolean generatedPassword = false;

    if (!StringUtils.hasText(effectivePassword) && protocol == RemoteDesktopProtocol.VNC) {
      if (credentialBinding != null) {
        effectivePassword = credentialBinding.password();
      } else if (hasStoredPassword) {
        effectivePassword = decryptPassword(profile.encryptedPassword());
      } else {
        effectivePassword = generatePassword(16);
        generatedPassword = true;
      }
    }

    String effectiveUsername = protocol == RemoteDesktopProtocol.RDP
        ? resolvePreferredValue(request.getUsername(),
            credentialBinding != null ? credentialBinding.username() : profile.username())
        : null;

    if (protocol == RemoteDesktopProtocol.RDP) {
      if (!StringUtils.hasText(effectiveUsername)) {
        throw new RemoteDesktopException(
            "Для автоматической настройки RDP укажите username в форме удаленного доступа");
      }
      if (!StringUtils.hasText(providedPassword) && credentialBinding == null && !hasStoredPassword) {
        throw new RemoteDesktopException(
            "Для автоматической настройки RDP укажите пароль в форме удаленного доступа");
      }
    }

    String setupCommand = protocol == RemoteDesktopProtocol.RDP
        ? os.autoConfigureRdpCommand()
        : os.autoConfigureVncCommand(effectivePassword);
    String commandResponse = pcClientRequestService.executeCommand(pc, setupCommand, null);
    String commandResult = extractCommandResult(commandResponse);
    ensureAutoSetupSucceeded(protocol, commandResult);

    RemoteDesktopSettingsUpdateDto updateRequest = new RemoteDesktopSettingsUpdateDto();
    updateRequest.setEnabled(true);
    updateRequest.setProtocol(protocol);
    updateRequest.setHost(resolvePreferredValue(request.getHost(), profile.host()));
    // Auto-setup enables the default service listener on the target host.
    // Do not preserve stale cross-protocol ports like SSH 22 inside a VNC profile.
    updateRequest.setPort(defaultPort(protocol));
    updateRequest.setUsername(protocol == RemoteDesktopProtocol.RDP ? effectiveUsername : null);
    updateRequest.setDomain(protocol == RemoteDesktopProtocol.RDP
        ? resolvePreferredValue(request.getDomain(), profile.domain())
        : null);
    updateRequest.setCredentialId(credentialId);
    updateRequest.setReadOnly(protocol == RemoteDesktopProtocol.VNC
        ? firstNonNull(request.getReadOnly(), profile.readOnly(), false)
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

  private void ensureAutoSetupSucceeded(RemoteDesktopProtocol protocol, String commandResult) {
    String successMarker = protocol == RemoteDesktopProtocol.RDP
        ? "Automatic RDP setup finished"
        : "Automatic x11vnc setup finished on port 5900";
    if (StringUtils.hasText(commandResult) && commandResult.contains(successMarker)) {
      return;
    }
    String trimmedResult = StringUtils.hasText(commandResult) ? commandResult.trim() : "";
    if (!StringUtils.hasText(trimmedResult)) {
      throw new RemoteDesktopException(
          "Автонастройка " + protocol.name() + " не подтвердила успешное завершение");
    }
    throw new RemoteDesktopException(trimmedResult);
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
    RemoteDesktopProfileState profile = getProfile(pc, protocol);
    RemoteDesktopCredentialBinding credentialBinding = resolveCredentialBinding(profile);
    if (!Boolean.TRUE.equals(profile.enabled())) {
      return;
    }

    String host = resolvedHost(pc, profile);
    if (!StringUtils.hasText(host)) {
      throw new RemoteDesktopException("Remote desktop host is empty");
    }

    if (protocol == RemoteDesktopProtocol.RDP || protocol == RemoteDesktopProtocol.SSH) {
      if (!StringUtils.hasText(resolveUsername(profile, credentialBinding))) {
        throw new RemoteDesktopException(protocol.name() + " username is required");
      }
      if (!StringUtils.hasText(resolvePassword(profile, credentialBinding))) {
        throw new RemoteDesktopException(protocol.name() + " password is required");
      }
      return;
    }

    if (!StringUtils.hasText(resolvePassword(profile, credentialBinding))) {
      throw new RemoteDesktopException("VNC password is required");
    }
  }

  private RemoteDesktopSettingsDto toSettingsDto(PC pc) {
    migrateLegacyProfileIfNeeded(pc);
    RemoteDesktopProtocol protocol = resolveProtocol(pc);
    RemoteDesktopProtocolSettingsDto vnc = toProtocolSettingsDto(pc, getProfile(pc, RemoteDesktopProtocol.VNC));
    RemoteDesktopProtocolSettingsDto rdp = toProtocolSettingsDto(pc, getProfile(pc, RemoteDesktopProtocol.RDP));
    RemoteDesktopProtocolSettingsDto ssh = toProtocolSettingsDto(pc, getProfile(pc, RemoteDesktopProtocol.SSH));
    RemoteDesktopProtocolSettingsDto selected = switch (protocol) {
      case VNC -> vnc;
      case RDP -> rdp;
      case SSH -> ssh;
    };

    return new RemoteDesktopSettingsDto(
        pc.getId(),
        selected.getEnabled(),
        protocol,
        selected.getHost(),
        selected.getResolvedHost(),
        selected.getPort(),
        selected.getUsername(),
        selected.getDomain(),
        selected.getReadOnly(),
        selected.getHasPassword(),
        vnc,
        rdp,
        ssh);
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

  private String resolvedHost(PC pc, RemoteDesktopProfileState profile) {
    String configured = normalize(profile.host());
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

  private String decryptPassword(String encryptedPassword) {
    if (!StringUtils.hasText(encryptedPassword)) {
      return null;
    }
    return secretCryptoService.decrypt(encryptedPassword);
  }

  private RemoteDesktopCredentialBinding resolveCredentialBinding(RemoteDesktopProfileState profile) {
    return resolveCredentialBinding(profile.credentialId());
  }

  private RemoteDesktopCredentialBinding resolveCredentialBinding(Long credentialId) {
    if (credentialId == null) {
      return null;
    }
    if (provisioningCredentialService == null) {
      throw new RemoteDesktopException("Provisioning credential service is unavailable");
    }
    ProvisioningCredential credential = provisioningCredentialService.findEntityById(credentialId);
    return new RemoteDesktopCredentialBinding(
        credential.getId(),
        credential.getName(),
        normalize(credential.getUsername()),
        provisioningCredentialService.decryptSecret(credential));
  }

  private String resolveUsername(RemoteDesktopProfileState profile,
      RemoteDesktopCredentialBinding credentialBinding) {
    return normalize(credentialBinding != null ? credentialBinding.username() : profile.username());
  }

  private String resolvePassword(RemoteDesktopProfileState profile,
      RemoteDesktopCredentialBinding credentialBinding) {
    return credentialBinding != null
        ? credentialBinding.password()
        : decryptPassword(profile.encryptedPassword());
  }

  private String generatePassword(int length) {
    StringBuilder password = new StringBuilder(length);
    for (int i = 0; i < length; i++) {
      int index = RANDOM.nextInt(GENERATED_PASSWORD_ALPHABET.length());
      password.append(GENERATED_PASSWORD_ALPHABET.charAt(index));
    }
    return password.toString();
  }

  private String buildEncryptedAuthData(PC pc, RemoteDesktopProfileState profile,
      RemoteDesktopCredentialBinding credentialBinding, String password, long expiresAtMillis) {
    try {
      Map<String, Object> root = new LinkedHashMap<>();
      root.put("username", "pc-" + pc.getId() + "-" + expiresAtMillis);
      root.put("expires", expiresAtMillis);

      Map<String, Object> connection = new LinkedHashMap<>();
      connection.put("protocol", profile.protocol().name().toLowerCase());
      connection.put("parameters", buildConnectionParameters(pc, profile, credentialBinding, password));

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
      RemoteDesktopProfileState profile,
      RemoteDesktopCredentialBinding credentialBinding,
      String password) {
    RemoteDesktopProtocol protocol = profile.protocol();
    Map<String, String> parameters = new LinkedHashMap<>();
    parameters.put("hostname", resolvedHost(pc, profile));
    parameters.put("port", String.valueOf(resolvePort(profile)));

    if (protocol == RemoteDesktopProtocol.RDP) {
      parameters.put("username", resolveUsername(profile, credentialBinding));
      parameters.put("password", password);
      parameters.put("security", "any");
      parameters.put("ignore-cert", "true");
      if (StringUtils.hasText(profile.domain())) {
        parameters.put("domain", profile.domain().trim());
      }
      return parameters;
    }

    if (protocol == RemoteDesktopProtocol.SSH) {
      parameters.put("username", resolveUsername(profile, credentialBinding));
      parameters.put("password", password);
      parameters.put("color-scheme", "green-black");
      parameters.put("font-size", "14");
      parameters.put("enable-sftp", "true");
      return parameters;
    }

    parameters.put("password", password);
    if (Boolean.TRUE.equals(profile.readOnly())) {
      parameters.put("read-only", "true");
    }
    return parameters;
  }

  private void applyProfileUpdate(PC pc, RemoteDesktopProtocol protocol,
      RemoteDesktopSettingsUpdateDto request) {
    Boolean enabled = Boolean.TRUE.equals(request.getEnabled());
    String host = normalizeHost(request.getHost(), pc.getIp());
    Integer port = request.getPort() == null ? defaultPort(protocol) : request.getPort();
    Long credentialId = request.getCredentialId();
    String username = protocol == RemoteDesktopProtocol.RDP || protocol == RemoteDesktopProtocol.SSH
        ? credentialId == null ? normalize(request.getUsername()) : null
        : null;
    String domain = protocol == RemoteDesktopProtocol.RDP
        ? normalize(request.getDomain())
        : null;
    Boolean readOnly = protocol == RemoteDesktopProtocol.VNC
        ? Boolean.TRUE.equals(request.getReadOnly())
        : null;

    RemoteDesktopProfileState current = getProfile(pc, protocol);
    String encryptedPassword = credentialId == null ? current.encryptedPassword() : null;
    if (credentialId != null) {
      resolveCredentialBinding(credentialId);
    } else {
      if (Boolean.TRUE.equals(request.getClearPassword())) {
        encryptedPassword = null;
      }
      String password = normalize(request.getPassword());
      if (password != null) {
        encryptedPassword = secretCryptoService.encrypt(password);
      }
    }

    writeProfile(pc, new RemoteDesktopProfileState(
        protocol,
        enabled,
        host,
        port,
        username,
        domain,
        encryptedPassword,
        credentialId,
        readOnly));
  }

  private RemoteDesktopProtocolSettingsDto toProtocolSettingsDto(PC pc,
      RemoteDesktopProfileState profile) {
    RemoteDesktopCredentialBinding credentialBinding = resolveCredentialBinding(profile);
    return new RemoteDesktopProtocolSettingsDto(
        Boolean.TRUE.equals(profile.enabled()),
        normalize(profile.host()),
        resolvedHost(pc, profile),
        resolvePort(profile),
        profile.protocol() == RemoteDesktopProtocol.VNC
            ? null
            : resolveUsername(profile, credentialBinding),
        normalize(profile.domain()),
        profile.protocol() == RemoteDesktopProtocol.VNC && Boolean.TRUE.equals(profile.readOnly()),
        StringUtils.hasText(resolvePassword(profile, credentialBinding)),
        profile.credentialId(),
        credentialBinding != null ? credentialBinding.name() : null);
  }

  private Integer resolvePort(RemoteDesktopProfileState profile) {
    return profile.port() == null ? defaultPort(profile.protocol()) : profile.port();
  }

  private RemoteDesktopProfileState getProfile(PC pc, RemoteDesktopProtocol protocol) {
    return switch (protocol) {
      case VNC -> new RemoteDesktopProfileState(
          protocol,
          pc.getRemoteDesktopVncEnabled(),
          pc.getRemoteDesktopVncHost(),
          pc.getRemoteDesktopVncPort(),
          null,
          null,
          pc.getRemoteDesktopVncEncryptedPassword(),
          pc.getRemoteDesktopVncCredentialId(),
          pc.getRemoteDesktopVncReadOnly());
      case RDP -> new RemoteDesktopProfileState(
          protocol,
          pc.getRemoteDesktopRdpEnabled(),
          pc.getRemoteDesktopRdpHost(),
          pc.getRemoteDesktopRdpPort(),
          pc.getRemoteDesktopRdpUsername(),
          pc.getRemoteDesktopRdpDomain(),
          pc.getRemoteDesktopRdpEncryptedPassword(),
          pc.getRemoteDesktopRdpCredentialId(),
          null);
      case SSH -> new RemoteDesktopProfileState(
          protocol,
          pc.getRemoteDesktopSshEnabled(),
          pc.getRemoteDesktopSshHost(),
          pc.getRemoteDesktopSshPort(),
          pc.getRemoteDesktopSshUsername(),
          null,
          pc.getRemoteDesktopSshEncryptedPassword(),
          pc.getRemoteDesktopSshCredentialId(),
          null);
    };
  }

  private void writeProfile(PC pc, RemoteDesktopProfileState profile) {
    switch (profile.protocol()) {
      case VNC -> {
        pc.setRemoteDesktopVncEnabled(profile.enabled());
        pc.setRemoteDesktopVncHost(profile.host());
        pc.setRemoteDesktopVncPort(profile.port());
        pc.setRemoteDesktopVncEncryptedPassword(profile.encryptedPassword());
        pc.setRemoteDesktopVncCredentialId(profile.credentialId());
        pc.setRemoteDesktopVncReadOnly(profile.readOnly());
      }
      case RDP -> {
        pc.setRemoteDesktopRdpEnabled(profile.enabled());
        pc.setRemoteDesktopRdpHost(profile.host());
        pc.setRemoteDesktopRdpPort(profile.port());
        pc.setRemoteDesktopRdpUsername(profile.username());
        pc.setRemoteDesktopRdpDomain(profile.domain());
        pc.setRemoteDesktopRdpEncryptedPassword(profile.encryptedPassword());
        pc.setRemoteDesktopRdpCredentialId(profile.credentialId());
      }
      case SSH -> {
        pc.setRemoteDesktopSshEnabled(profile.enabled());
        pc.setRemoteDesktopSshHost(profile.host());
        pc.setRemoteDesktopSshPort(profile.port());
        pc.setRemoteDesktopSshUsername(profile.username());
        pc.setRemoteDesktopSshEncryptedPassword(profile.encryptedPassword());
        pc.setRemoteDesktopSshCredentialId(profile.credentialId());
      }
    }
  }

  private void migrateLegacyProfileIfNeeded(PC pc) {
    if (!hasLegacyRemoteDesktopData(pc)) {
      return;
    }

    RemoteDesktopProtocol protocol = resolveProtocol(pc);
    if (hasProfileData(pc, protocol)) {
      return;
    }

    writeProfile(pc, new RemoteDesktopProfileState(
        protocol,
        pc.getRemoteDesktopEnabled(),
        pc.getRemoteDesktopHost(),
        pc.getRemoteDesktopPort(),
        protocol == RemoteDesktopProtocol.VNC ? null : pc.getRemoteDesktopUsername(),
        protocol == RemoteDesktopProtocol.RDP ? pc.getRemoteDesktopDomain() : null,
        pc.getRemoteDesktopEncryptedPassword(),
        null,
        protocol == RemoteDesktopProtocol.VNC ? pc.getRemoteDesktopReadOnly() : null));
  }

  private boolean hasLegacyRemoteDesktopData(PC pc) {
    return pc.getRemoteDesktopEnabled() != null
        || pc.getRemoteDesktopProtocol() != null
        || pc.getRemoteDesktopHost() != null
        || pc.getRemoteDesktopPort() != null
        || StringUtils.hasText(pc.getRemoteDesktopUsername())
        || StringUtils.hasText(pc.getRemoteDesktopDomain())
        || StringUtils.hasText(pc.getRemoteDesktopEncryptedPassword())
        || pc.getRemoteDesktopReadOnly() != null;
  }

  private boolean hasProfileData(PC pc, RemoteDesktopProtocol protocol) {
    RemoteDesktopProfileState profile = getProfile(pc, protocol);
    return profile.enabled() != null
        || profile.host() != null
        || profile.port() != null
        || StringUtils.hasText(profile.username())
        || StringUtils.hasText(profile.domain())
        || StringUtils.hasText(profile.encryptedPassword())
        || profile.credentialId() != null
        || profile.readOnly() != null;
  }

  private void syncLegacyFields(PC pc, RemoteDesktopProtocol protocol) {
    RemoteDesktopProfileState profile = getProfile(pc, protocol);
    pc.setRemoteDesktopEnabled(profile.enabled());
    pc.setRemoteDesktopProtocol(protocol);
    pc.setRemoteDesktopHost(profile.host());
    pc.setRemoteDesktopPort(profile.port());
    pc.setRemoteDesktopUsername(profile.username());
    pc.setRemoteDesktopDomain(profile.domain());
    pc.setRemoteDesktopEncryptedPassword(profile.encryptedPassword());
    pc.setRemoteDesktopReadOnly(profile.readOnly());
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
