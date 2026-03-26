package com.lazydev.pc.service;

import com.lazydev.pc.model.WakeOnLanRelayRequest;
import com.lazydev.pc.model.WakeOnLanRelayResponse;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

@Service
@Log4j2
public class WakeOnLanService {

  private final RestTemplate restTemplate;
  private final String relayBaseUrl;

  @Autowired
  public WakeOnLanService(@Value("${wol.relay.base-url:http://localhost:8081}") String relayBaseUrl,
      @Value("${wol.relay.connect-timeout-ms:2000}") long connectTimeoutMs,
      @Value("${wol.relay.read-timeout-ms:5000}") long readTimeoutMs) {
    this(createRestTemplate(connectTimeoutMs, readTimeoutMs), relayBaseUrl);
  }

  WakeOnLanService(RestTemplate restTemplate, String relayBaseUrl) {
    this.restTemplate = restTemplate;
    this.relayBaseUrl = normalizeBaseUrl(relayBaseUrl);
  }

  public void wake(String macAddress, String broadcastIp, int port) {
    wake(macAddress, broadcastIp, Integer.valueOf(port), null);
  }

  public void wake(String macAddress, String preferredAddress, Integer preferredPort,
      String fallbackIp) {
    WakeOnLanRelayRequest request = new WakeOnLanRelayRequest(macAddress, preferredAddress,
        preferredPort, fallbackIp);
    String url = relayBaseUrl + "/relay/wake";
    log.info("Relaying Wake-on-LAN request: mac={}, preferredAddress={}, preferredPort={}, fallbackIp={}, relay={}",
        macAddress, preferredAddress, preferredPort, fallbackIp, relayBaseUrl);
    try {
      WakeOnLanRelayResponse response = restTemplate.postForObject(url, request,
          WakeOnLanRelayResponse.class);
      log.info("Wake-on-LAN relay request completed: mac={}, relay={}, sentPackets={}, targetCount={}",
          macAddress, relayBaseUrl,
          response == null ? null : response.sentPackets(),
          response == null || response.targets() == null ? 0 : response.targets().size());
    } catch (Exception e) {
      log.error("Wake-on-LAN relay request failed: mac={}, relay={}",
          macAddress, relayBaseUrl, e);
      throw new IllegalStateException("Failed to relay Wake-on-LAN request", e);
    }
  }

  private static String normalizeBaseUrl(String relayBaseUrl) {
    if (!StringUtils.hasText(relayBaseUrl)) {
      throw new IllegalArgumentException("wol.relay.base-url must not be blank");
    }
    return relayBaseUrl.endsWith("/")
        ? relayBaseUrl.substring(0, relayBaseUrl.length() - 1)
        : relayBaseUrl;
  }

  private static RestTemplate createRestTemplate(long connectTimeoutMs, long readTimeoutMs) {
    SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
    requestFactory.setConnectTimeout(Math.toIntExact(connectTimeoutMs));
    requestFactory.setReadTimeout(Math.toIntExact(readTimeoutMs));
    return new RestTemplate(requestFactory);
  }
}
