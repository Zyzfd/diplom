package com.lazydev.pc.service;

import static org.springframework.http.HttpMethod.POST;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

class WakeOnLanServiceTest {

  @Test
  void relaysWakeRequestToExternalService() {
    RestTemplate restTemplate = new RestTemplate();
    MockRestServiceServer server = MockRestServiceServer.createServer(restTemplate);
    WakeOnLanService service = new WakeOnLanService(restTemplate, "http://wol-relay-http:8081");

    server.expect(requestTo("http://wol-relay-http:8081/relay/wake"))
        .andExpect(method(POST))
        .andExpect(content().json("""
            {
              "macAddress": "AA:BB:CC:DD:EE:FF",
              "preferredAddress": "192.168.0.255",
              "preferredPort": 9,
              "fallbackIp": "192.168.0.100"
            }
            """, true))
        .andRespond(withSuccess("""
            {
              "sentPackets": 9,
              "targets": [
                "192.168.0.255:9"
              ]
            }
            """, MediaType.APPLICATION_JSON));

    service.wake("AA:BB:CC:DD:EE:FF", "192.168.0.255", 9, "192.168.0.100");

    server.verify();
  }
}
