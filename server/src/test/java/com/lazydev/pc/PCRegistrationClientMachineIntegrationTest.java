package com.lazydev.pc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCRegisterDto;
import com.lazydev.pc.repository.MacNotFoundException;
import com.lazydev.pc.repository.PCRegistrationRepository;
import com.lazydev.pc.repository.PCRepository;
import com.lazydev.pc.service.PCService;
import com.lazydev.program.model.Program;
import com.lazydev.program.repository.ProgramRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class PCRegistrationClientMachineIntegrationTest {

  @Autowired
  private MockMvc mvc;

  @Autowired
  private ObjectMapper objectMapper;

  @Autowired
  private PCRepository pcRepository;

  @Autowired
  private ProgramRepository programRepository;

  @Autowired
  private PCRegistrationRepository pcRegistrationRepository;

  @Autowired
  private PCService pcService;

  @Container
  private static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(
      DockerImageName
          .parse("harbor.zyzf.space/dockerhub/library/postgres:16-alpine")
          .asCompatibleSubstituteFor("postgres"));

  @Container
  private static final GenericContainer<?> clientMachine = new GenericContainer<>(
      DockerImageName
          .parse("registry.zyzf.space/main/diplom:machine-test-latest"))
              .withExposedPorts(9876).waitingFor(Wait.forHealthcheck());

  @DynamicPropertySource
  static void configureProperties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", postgres::getJdbcUrl);
    registry.add("spring.datasource.username", postgres::getUsername);
    registry.add("spring.datasource.password", postgres::getPassword);
    registry.add("spring.jpa.generate-ddl", () -> true);
  }

  @Test
  void registrationFillsProgramsFromClientMachine() throws Exception {
    RestTemplate restTemplate = new RestTemplate();
    ResponseEntity<PCRegisterDto> responseEntity = restTemplate.getForEntity(
        "http://" + clientMachine.getHost() + ":"
            + clientMachine.getMappedPort(9876) + "/health",
        PCRegisterDto.class);
    PCRegisterDto dto = responseEntity.getBody();
    assertThat(dto).isNotNull();

    mvc.perform(post("http://localhost:8080/registration/")
        .contentType(MediaType.APPLICATION_JSON)
        .accept(MediaType.APPLICATION_JSON)
        .content(objectMapper.writeValueAsString(dto)))
        .andExpect(status().is2xxSuccessful()).andReturn();

    PC pc = pcRepository.findOneByMacIgnoreCase(dto.getMac())
        .orElseThrow(() -> new MacNotFoundException(dto.getMac()));
    assertThat(pc.getClientPort()).isEqualTo(9876);

    List<Program> programs = programRepository.findByPcId(pc.getId());
    assertThat(programs).isNotEmpty();
    assertThat(programs).extracting(Program::getInstallSource)
        .containsOnly("dpkg");

    programRepository.deleteAll();
    pcRegistrationRepository.deleteAll();
    pcRepository.deleteAll();
  }
}
