package com.lazydev.command.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import com.lazydev.pc.model.PC;
import org.junit.jupiter.api.Test;

class CommandServiceUriEncodingTest {

  @Test
  void buildCommandUriEncodesPlusSignsAndUsesConfiguredClientPort() {
    PC pc = new PC();
    pc.setIp("192.168.0.100");
    pc.setClientPort(12345);

    URI uri = CommandService.buildCommandUri(pc,
        "powershell -Command \"Write-Output ('Started service: ' + $serviceName)\"",
        null);

    assertThat(uri.toString())
        .contains(":12345/command?cmd=")
        .contains("cmd=")
        .contains("%2B")
        .doesNotContain("cmd=powershell -Command");
  }
}
