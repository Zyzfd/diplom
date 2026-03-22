package com.lazydev.healthcheck;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCRegisterDto;
import com.lazydev.pc.service.PCClientEndpointResolver;
import com.lazydev.pc.service.PCService;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.util.Timeout;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

@RequiredArgsConstructor
public class HealthckeckRunnable implements Runnable {
  private final PC pc;
  private final PCService pcService;

  public void run() {
    final URI uri = PCClientEndpointResolver.buildHealthUri(pc);
    RestTemplate restTemplate = new RestTemplate(getClientHttpRequestFactory());

    try {
      ResponseEntity<PCRegisterDto> responseEntity = restTemplate
          .getForEntity(uri, PCRegisterDto.class);

      if (responseEntity.getStatusCode().is2xxSuccessful()) {
        PCRegisterDto pcRegisterDto = responseEntity.getBody();
        pcService.register(pcRegisterDto);
      } else {
        System.err.println(
            "Unexpected HTTP status: " + responseEntity.getStatusCode());
        pcService.unregister(pc.getId());
      }
    } catch (HttpClientErrorException e) {
      // Handle HTTP client errors (4xx status codes)
      if (e.getStatusCode().is4xxClientError()) {
        System.err.println(
            "Client error: " + e.getStatusCode() + " - " + e.getStatusText());
        System.err.println("Response Body: " + e.getResponseBodyAsString());
      } else {
        System.err.println("Unexpected HTTP status: " + e.getStatusCode());
      }
      pcService.unregister(pc.getId());
    } catch (Exception e) {
      // Handle other exceptions
      System.err.println("An error occurred: " + e.getMessage());
      pcService.unregister(pc.getId());
    }
  }

  private ClientHttpRequestFactory getClientHttpRequestFactory() {
    int timeoutMillis = 5000;

    Timeout timeout = Timeout.ofMilliseconds(timeoutMillis);
    RequestConfig requestConfig = RequestConfig.custom()
        .setConnectTimeout(timeout).setResponseTimeout(timeout).build();

    CloseableHttpClient httpClient = HttpClients.custom()
        .setDefaultRequestConfig(requestConfig).build();

    return new HttpComponentsClientHttpRequestFactory(httpClient);
  }
}
