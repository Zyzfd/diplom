package com.lazydev.pc.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

class WakeOnLanServiceTargetTest {

  @Test
  void wrapsRelayFailures() {
    RestTemplate restTemplate = new RestTemplate();
    MockRestServiceServer server = MockRestServiceServer.createServer(restTemplate);
    WakeOnLanService service = new WakeOnLanService(restTemplate, "http://wol-relay-http:8081/");

    server.expect(requestTo("http://wol-relay-http:8081/relay/wake"))
        .andExpect(method(POST))
        .andRespond(withServerError());

    assertThatThrownBy(() -> service.wake("AA:BB:CC:DD:EE:FF", "192.168.0.255", 9,
        "192.168.0.100"))
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("Failed to relay Wake-on-LAN request");

    server.verify();
  }
}
