package com.lazydev.command;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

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
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.repository.PCRepository;

import static org.assertj.core.api.Assertions.assertThat;

import lombok.SneakyThrows;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class CommandControllerTest {

  @Autowired
  private MockMvc mvc;

  @Autowired
  private PCRepository pcRepository;

  @Container
  private static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(
      DockerImageName.parse("postgres:16-alpine"));

  @Container
  private static final GenericContainer<?> clientMachine = new GenericContainer<>(
      DockerImageName.parse("registry.zyzf.space/root/remote-administration:machine-latest")).withExposedPorts(9876, 9876).withAccessToHost(true);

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

  @Test
  void updateCommandTest() {

  }

  @Test
  void poweroffCommandTest() {

  }
  
  @Test
  void getApplicationsCommandTest() {

  }

  @Test
  @SneakyThrows
  void customCommandTest() {
    // while(!clientMachine.isRunning()) {
    //   continue;
    // }
    List<PC> pcs = pcRepository.findAll();
    System.out.println(pcs);
    assertThat(pcs)
      .hasSize(1)
      .extracting(PC::getName)
      .containsExactly("MainPc");
    
    MvcResult result = request("http://localhost:8080/custom/command?command=ls&pcId=" + pcs.get(0).getId() + "&userId=1");
    System.out.println(result.getResponse().getContentAsString());
    assertThat(result.getResponse().getContentAsString()).isNotBlank();
  }
}
