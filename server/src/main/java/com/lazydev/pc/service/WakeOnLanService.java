package com.lazydev.pc.service;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

@Service
public class WakeOnLanService {
  private static final Pattern MAC_PATTERN = Pattern.compile("^[0-9A-Fa-f]{2}([:-][0-9A-Fa-f]{2}){5}$");

  public void wake(String macAddress, String broadcastIp, int port) {
    if (macAddress == null || !MAC_PATTERN.matcher(macAddress).matches()) {
      throw new IllegalArgumentException("Invalid MAC address: " + macAddress);
    }
    try (DatagramSocket socket = new DatagramSocket()) {
      byte[] macBytes = parseMac(macAddress);
      byte[] packet = new byte[6 + 16 * macBytes.length];
      for (int i = 0; i < 6; i++) {
        packet[i] = (byte) 0xFF;
      }
      for (int i = 6; i < packet.length; i += macBytes.length) {
        System.arraycopy(macBytes, 0, packet, i, macBytes.length);
      }
      InetAddress address = InetAddress.getByName(broadcastIp);
      DatagramPacket datagramPacket = new DatagramPacket(packet, packet.length, address, port);
      socket.setBroadcast(true);
      socket.send(datagramPacket);
    } catch (Exception e) {
      throw new IllegalStateException("Failed to send Wake-on-LAN packet", e);
    }
  }

  private byte[] parseMac(String macAddress) {
    String[] parts = macAddress.split("[:-]");
    byte[] bytes = new byte[6];
    for (int i = 0; i < 6; i++) {
      bytes[i] = (byte) Integer.parseInt(parts[i], 16);
    }
    return bytes;
  }
}
