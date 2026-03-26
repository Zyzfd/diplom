package com.lazydev.wolrelay.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class WakeOnLanSenderTest {

  @Test
  void buildsMagicPacket() {
    WakeOnLanSender service = new WakeOnLanSender();
    byte[] received = service.buildMagicPacket("AA:BB:CC:DD:EE:FF");

    assertThat(received.length).isEqualTo(6 + 16 * 6);
    for (int i = 0; i < 6; i++) {
      assertThat(received[i]).isEqualTo((byte) 0xFF);
    }
    byte[] mac = new byte[] {(byte) 0xAA, (byte) 0xBB, (byte) 0xCC, (byte) 0xDD, (byte) 0xEE,
        (byte) 0xFF};
    for (int i = 6; i < received.length; i++) {
      assertThat(received[i]).isEqualTo(mac[(i - 6) % 6]);
    }
  }
}
