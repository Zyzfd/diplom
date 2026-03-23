package com.lazydev.pc.service;

import com.lazydev.pc.model.PC;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public final class PCClientEndpointResolver {
  public static final int DEFAULT_CLIENT_PORT = 9876;

  private PCClientEndpointResolver() {
  }

  public static int resolveClientPort(PC pc) {
    if (pc != null && pc.getClientPort() != null
        && pc.getClientPort() >= 1 && pc.getClientPort() <= 65535) {
      return pc.getClientPort();
    }
    return DEFAULT_CLIENT_PORT;
  }

  public static URI buildCommandUri(PC pc, String command, Long userId) {
    return buildCommandUri(pc, resolveClientPort(pc), command, userId);
  }

  public static URI buildCommandUri(PC pc, int port, String command, Long userId) {
    String encodedCommand = URLEncoder.encode(command, StandardCharsets.UTF_8)
        .replace("+", "%20");
    StringBuilder builder = new StringBuilder("http://")
        .append(pc.getIp())
        .append(":")
        .append(port)
        .append("/command?cmd=")
        .append(encodedCommand);
    if (userId != null) {
      builder.append("&user=").append(userId);
    }
    return URI.create(builder.toString());
  }

  public static URI buildHealthUri(PC pc) {
    return buildHealthUri(pc, resolveClientPort(pc));
  }

  public static URI buildHealthUri(PC pc, int port) {
    return URI.create("http://" + pc.getIp() + ":" + port + "/health");
  }
}
