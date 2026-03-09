package com.lazydev.pc.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashSet;
import org.junit.jupiter.api.Test;

class WakeOnLanServiceTargetTest {

  @Test
  void buildsTargetsWithBroadcastFallbackIpAndCommonPorts() {
    LinkedHashSet<WakeOnLanService.WakeTarget> targets = WakeOnLanService
        .buildTargets("192.168.0.255", 9, "192.168.0.100");

    assertThat(targets).contains(
        new WakeOnLanService.WakeTarget("192.168.0.255", 9),
        new WakeOnLanService.WakeTarget("192.168.0.255", 7),
        new WakeOnLanService.WakeTarget("192.168.0.255", 40000),
        new WakeOnLanService.WakeTarget("255.255.255.255", 9),
        new WakeOnLanService.WakeTarget("255.255.255.255", 40000),
        new WakeOnLanService.WakeTarget("192.168.0.100", 9),
        new WakeOnLanService.WakeTarget("192.168.0.100", 40000));
  }
}
