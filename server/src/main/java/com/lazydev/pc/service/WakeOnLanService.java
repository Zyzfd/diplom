package com.lazydev.pc.service;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import lombok.extern.log4j.Log4j2;
import org.springframework.util.StringUtils;
import org.springframework.stereotype.Service;

@Service
@Log4j2
public class WakeOnLanService {
  private static final Pattern MAC_PATTERN = Pattern.compile("^[0-9A-Fa-f]{2}([:-][0-9A-Fa-f]{2}){5}$");
  private static final String LIMITED_BROADCAST_IP = "255.255.255.255";
  private static final List<Integer> COMMON_WOL_PORTS = List.of(9, 7, 40000);
  private static final int SEND_REPEATS = 3;
  private static final long REPEAT_DELAY_MS = 100L;

  public void wake(String macAddress, String broadcastIp, int port) {
    wake(macAddress, broadcastIp, Integer.valueOf(port), null);
  }

  public void wake(String macAddress, String preferredAddress, Integer preferredPort, String fallbackIp) {
    LinkedHashSet<WakeTarget> targets = buildTargets(preferredAddress, preferredPort, fallbackIp);
    wake(macAddress, targets);
  }

  void wake(String macAddress, Collection<WakeTarget> targets) {
    if (macAddress == null || !MAC_PATTERN.matcher(macAddress).matches()) {
      throw new IllegalArgumentException("Invalid MAC address: " + macAddress);
    }
    if (targets == null || targets.isEmpty()) {
      throw new IllegalArgumentException("Wake-on-LAN targets are empty");
    }
    byte[] packet = buildMagicPacket(macAddress);
    int sentPackets = 0;
    Exception lastError = null;
    log.info("Sending Wake-on-LAN packet: mac={}, targets={}, repeats={}",
        macAddress, targets, SEND_REPEATS);
    try (DatagramSocket socket = new DatagramSocket()) {
      socket.setBroadcast(true);
      for (WakeTarget target : targets) {
        try {
          InetAddress address = InetAddress.getByName(target.address());
          for (int i = 0; i < SEND_REPEATS; i++) {
            DatagramPacket datagramPacket = new DatagramPacket(packet, packet.length, address, target.port());
            socket.send(datagramPacket);
            sentPackets++;
            if (i + 1 < SEND_REPEATS) {
              Thread.sleep(REPEAT_DELAY_MS);
            }
          }
          log.info("Wake-on-LAN packet sent: mac={}, target={}:{}, sentPacketsForTarget={}",
              macAddress, target.address(), target.port(), SEND_REPEATS);
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
          throw new IllegalStateException("Wake-on-LAN sending was interrupted", e);
        } catch (Exception e) {
          lastError = e;
          log.warn("Failed to send Wake-on-LAN packet to {}:{} for mac {}", target.address(),
              target.port(), macAddress, e);
        }
      }
    } catch (Exception e) {
      throw new IllegalStateException("Failed to initialize Wake-on-LAN sender", e);
    }
    if (sentPackets == 0) {
      throw new IllegalStateException("Failed to send Wake-on-LAN packet", lastError);
    }
    log.info("Wake-on-LAN sending completed: mac={}, totalSentPackets={}", macAddress, sentPackets);
  }

  static LinkedHashSet<WakeTarget> buildTargets(String preferredAddress, Integer preferredPort,
      String fallbackIp) {
    LinkedHashSet<String> addresses = new LinkedHashSet<>();
    if (StringUtils.hasText(preferredAddress)) {
      addresses.add(preferredAddress.trim());
    }
    if (StringUtils.hasText(fallbackIp)) {
      addresses.add(fallbackIp.trim());
    }
    addresses.add(LIMITED_BROADCAST_IP);

    LinkedHashSet<Integer> ports = new LinkedHashSet<>();
    if (preferredPort != null && preferredPort > 0) {
      ports.add(preferredPort);
    }
    ports.addAll(COMMON_WOL_PORTS);

    LinkedHashSet<WakeTarget> targets = new LinkedHashSet<>();
    for (String address : addresses) {
      for (Integer port : ports) {
        targets.add(new WakeTarget(address, port));
      }
    }
    return targets;
  }

  byte[] buildMagicPacket(String macAddress) {
    return buildMagicPacket(parseMac(macAddress));
  }

  private byte[] buildMagicPacket(byte[] macBytes) {
    byte[] packet = new byte[6 + 16 * macBytes.length];
    for (int i = 0; i < 6; i++) {
      packet[i] = (byte) 0xFF;
    }
    for (int i = 6; i < packet.length; i += macBytes.length) {
      System.arraycopy(macBytes, 0, packet, i, macBytes.length);
    }
    return packet;
  }

  private byte[] parseMac(String macAddress) {
    String[] parts = macAddress.split("[:-]");
    byte[] bytes = new byte[6];
    for (int i = 0; i < 6; i++) {
      bytes[i] = (byte) Integer.parseInt(parts[i], 16);
    }
    return bytes;
  }

  record WakeTarget(String address, int port) {
    WakeTarget {
      Objects.requireNonNull(address, "address");
    }
  }
}
