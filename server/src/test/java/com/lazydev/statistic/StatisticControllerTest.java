package com.lazydev.statistic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.shaded.com.fasterxml.jackson.databind.ObjectMapper;
import org.testcontainers.utility.DockerImageName;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.repository.PCRegistrationRepository;
import com.lazydev.pc.repository.PCRepository;

import lombok.SneakyThrows;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class StatisticControllerTest {

  @Autowired
  private MockMvc mvc;

  @Autowired
  private PCRepository pcRepository;

  @Autowired
  private PCRegistrationRepository pcRegistrationRepository;

  @Container
  private static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(
      DockerImageName.parse("postgres:16-alpine"));

  @Container
  private static final GenericContainer<?> clientMachine = new GenericContainer<>(
      DockerImageName.parse("registry.zyzf.space/root/remote-administration:machine-test-latest"))
      .withExposedPorts(9876)
      .withAccessToHost(true).waitingFor(Wait.forHealthcheck());

  @DynamicPropertySource
  static void configureProperties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", postgres::getJdbcUrl);
    registry.add("spring.datasource.username", postgres::getUsername);
    registry.add("spring.datasource.password", postgres::getPassword);
    registry.add("spring.jpa.generate-ddl", () -> true);
  }

  @SneakyThrows
  MvcResult request(String url) {
    return mvc.perform(get(url))
        .andExpect(status().is2xxSuccessful())
        .andReturn();
  }

  void restartClientMachine() {
    System.out.println("Restarting Client Machine");
    clientMachine.stop();
    clientMachine.start();
  }

  // @AfterAll
  // void clean() {
  // pcRegistrationRepository.deleteAll();
  // pcRepository.deleteAll();
  // }

  @Test
  @SneakyThrows
  void registerStatisticTest() {
    // restartClientMachine();
    List<PC> pcs = pcRepository.findAll();
    while (pcs.isEmpty()) {
      Thread.sleep(1000);
      pcs = pcRepository.findAll();
      System.out.println(pcs);
    }

    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    MvcResult result = request(
        "http://localhost:8080/statistic/register?dateFrom=" + LocalDate.now().format(formatter) + "&dateTo="
            + LocalDate.now().format(formatter));

    assertThat(result.getResponse().getContentAsString()).isNotBlank();
  }

  // @Test
  // @SneakyThrows
  // void aliveStatisticTest() {
  // restartClientMachine();
  //
  // List<PC> pcs = pcRepository.findAll();
  // while (pcs.isEmpty()) {
  // Thread.sleep(1000);
  // pcs = pcRepository.findAll();
  // System.out.println(pcs);
  // }
  //
  // DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");
  //
  // MvcResult result = request(
  // "http://localhost:8080/statistic/alive?dateFrom=" +
  // LocalDate.now().format(formatter) + "&dateTo="
  // + LocalDate.now().format(formatter));
  //
  // assertThat(result.getResponse().getContentAsString()).isNotBlank();
  // }
  //
  // @Test
  // @SneakyThrows
  // void getAllPCsTest() {
  // restartClientMachine();
  //
  // List<PC> pcs = pcRepository.findAll();
  // while (pcs.isEmpty()) {
  // Thread.sleep(1000);
  // pcs = pcRepository.findAll();
  // System.out.println(pcs);
  // }
  //
  // MvcResult result = request("http://localhost:8080/statistic/");
  //
  // assertThat(result.getResponse().getContentAsString())
  // .isEqualTo(new ObjectMapper().writeValueAsString(pcs));
  // }
  //
  // @Test
  // @SneakyThrows
  // void getPCByIdTest() {
  // restartClientMachine();
  //
  // List<PC> pcs = pcRepository.findAll();
  // while (pcs.isEmpty()) {
  // Thread.sleep(1000);
  // pcs = pcRepository.findAll();
  // System.out.println(pcs);
  // }
  //
  // PC pc = pcs.getLast();
  // MvcResult result = request("http://localhost:8080/statistic/" + pc.getId());
  //
  // assertThat(result.getResponse().getContentAsString())
  // .isEqualTo(new ObjectMapper().writeValueAsString(pc));
  // }
}
