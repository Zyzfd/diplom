package com.lazydev.pc;

import static org.assertj.core.api.Assertions.assertThat;

import com.lazydev.pc.service.WakeOnLanService;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class WakeOnLanServiceTest {

  @Test
  void sendsMagicPacket() throws Exception {
    WakeOnLanService service = new WakeOnLanService();
    ArrayBlockingQueue<byte[]> queue = new ArrayBlockingQueue<>(1);

    DatagramSocket serverSocket = new DatagramSocket(0);
    int port = serverSocket.getLocalPort();
    Thread listener = new Thread(() -> {
      try {
        byte[] buf = new byte[1024];
        DatagramPacket packet = new DatagramPacket(buf, buf.length);
        serverSocket.receive(packet);
        byte[] data = new byte[packet.getLength()];
        System.arraycopy(packet.getData(), 0, data, 0, packet.getLength());
        queue.offer(data);
      } catch (Exception ignored) {
      } finally {
        serverSocket.close();
      }
    });
    listener.setDaemon(true);
    listener.start();

    service.wake("AA:BB:CC:DD:EE:FF", "127.0.0.1", port);

    byte[] received = queue.poll(3, TimeUnit.SECONDS);
    assertThat(received).isNotNull();
    assertThat(received.length).isEqualTo(6 + 16 * 6);
    for (int i = 0; i < 6; i++) {
      assertThat(received[i]).isEqualTo((byte) 0xFF);
    }
    byte[] mac = new byte[] {(byte) 0xAA, (byte) 0xBB, (byte) 0xCC, (byte) 0xDD, (byte) 0xEE, (byte) 0xFF};
    for (int i = 6; i < received.length; i++) {
      assertThat(received[i]).isEqualTo(mac[(i - 6) % 6]);
    }
  }
}
