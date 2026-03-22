package com.lazydev.wolrelay.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashSet;
import org.junit.jupiter.api.Test;

class WakeOnLanSenderTargetTest {

  @Test
  void buildsTargetsWithBroadcastFallbackIpAndCommonPorts() {
    LinkedHashSet<WakeOnLanSender.WakeTarget> targets = WakeOnLanSender
        .buildTargets("192.168.0.255", 9, "192.168.0.100");

    assertThat(targets).contains(
        new WakeOnLanSender.WakeTarget("192.168.0.255", 9),
        new WakeOnLanSender.WakeTarget("192.168.0.255", 7),
        new WakeOnLanSender.WakeTarget("192.168.0.255", 40000),
        new WakeOnLanSender.WakeTarget("255.255.255.255", 9),
        new WakeOnLanSender.WakeTarget("255.255.255.255", 40000),
        new WakeOnLanSender.WakeTarget("192.168.0.100", 9),
        new WakeOnLanSender.WakeTarget("192.168.0.100", 40000));
  }
}
