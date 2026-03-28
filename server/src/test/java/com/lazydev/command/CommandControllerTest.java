package com.lazydev.command;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCRegisterDto;
import com.lazydev.pc.repository.PCRegistrationRepository;
import com.lazydev.pc.repository.PCRepository;
import com.lazydev.pc.service.PCService;
import com.lazydev.auth.service.AuthTokenService;
import com.lazydev.user.model.User;
import com.lazydev.user.repository.UserRepository;
import com.lazydev.user.service.UserService;
import java.util.List;
import lombok.SneakyThrows;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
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
class CommandControllerTest {

  @Autowired
  private MockMvc mvc;

  @Autowired
  private PCRepository pcRepository;

  @Autowired
  private PCRegistrationRepository pcRegistrationRepository;

  @Autowired
  private PCService pcService;

  @Autowired
  private UserRepository userRepository;

  @Autowired
  private UserService userService;

  @Autowired
  private AuthTokenService authTokenService;

  @Container
  private static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(
      DockerImageName
          .parse("harbor.zyzf.space/dockerhub/library/postgres:16-alpine")
          .asCompatibleSubstituteFor("postgres"));

  @Container
  private static final GenericContainer<?> clientMachine = new GenericContainer<>(
      DockerImageName
          .parse("registry.zyzf.space/main/diplom:machine-test-latest"))
              .withExposedPorts(9876).withAccessToHost(true)
              .waitingFor(Wait.forHealthcheck());

  @DynamicPropertySource
  static void configureProperties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", postgres::getJdbcUrl);
    registry.add("spring.datasource.username", postgres::getUsername);
    registry.add("spring.datasource.password", postgres::getPassword);
    registry.add("spring.jpa.generate-ddl", () -> true);
    registry.add("auth.token.secret", () -> "test-auth-token-secret");
  }

  private String authorizationHeader() {
    User user = userRepository.findOneByLoginIgnoreCase("admin")
        .orElseGet(() -> userService.createUser("admin", "password",
            "admin@example.com", "password"));
    return "Bearer " + authTokenService.issueToken(user);
  }

  @SneakyThrows
  MvcResult request(String url) {
    return mvc.perform(get(url).header("Authorization", authorizationHeader()))
        .andExpect(status().is2xxSuccessful())
        .andReturn();
  }

  @Test
  @SneakyThrows
  void updateCommandTest() {
    RestTemplate restTemplate = new RestTemplate();
    ResponseEntity<PCRegisterDto> responseEntity = restTemplate.getForEntity(
        "http://" + clientMachine.getHost() + ":"
            + clientMachine.getMappedPort(9876) + "/health",
        PCRegisterDto.class);

    pcService.register(responseEntity.getBody());

    List<PC> pcs = pcRepository.findAll();
    assertThat(pcs).hasSize(1).extracting(PC::getName)
        .containsExactly("MainPc");

    MvcResult result = request(
        "http://localhost:8080/command/?command=update&pcId="
            + pcs.get(0).getId());
    assertThat(result.getResponse().getContentAsString()).isNotBlank();
    assertThat(result.getResponse().getContentType())
        .isEqualTo("application/json");

    pcRegistrationRepository.deleteAll();
    pcRepository.deleteAll();
  }

  @Test
  @SneakyThrows
  void poweroffCommandTest() {
    RestTemplate restTemplate = new RestTemplate();
    ResponseEntity<PCRegisterDto> responseEntity = restTemplate.getForEntity(
        "http://" + clientMachine.getHost() + ":"
            + clientMachine.getMappedPort(9876) + "/health",
        PCRegisterDto.class);

    pcService.register(responseEntity.getBody());

    List<PC> pcs = pcRepository.findAll();
    assertThat(pcs).hasSize(1).extracting(PC::getName)
        .containsExactly("MainPc");

    MvcResult result = request(
        "http://localhost:8080/command/?command=poweroff&pcId="
            + pcs.get(0).getId());
    assertThat(result.getResponse().getContentAsString()).isNotBlank();
    assertThat(result.getResponse().getContentType())
        .isEqualTo("application/json");

    PC refreshed = pcRepository.findById(pcs.get(0).getId()).orElseThrow();
    assertThat(refreshed.getAlive()).isFalse();
    assertThat(pcRegistrationRepository.findByPc(refreshed))
        .extracting(registration -> registration.getAlive())
        .contains(true, false);

    pcRegistrationRepository.deleteAll();
    pcRepository.deleteAll();
  }

  @Test
  @SneakyThrows
  void rebootCommandTest() {
    RestTemplate restTemplate = new RestTemplate();
    ResponseEntity<PCRegisterDto> responseEntity = restTemplate.getForEntity(
        "http://" + clientMachine.getHost() + ":"
            + clientMachine.getMappedPort(9876) + "/health",
        PCRegisterDto.class);

    pcService.register(responseEntity.getBody());

    List<PC> pcs = pcRepository.findAll();
    assertThat(pcs).hasSize(1).extracting(PC::getName)
        .containsExactly("MainPc");

    MvcResult result = request(
        "http://localhost:8080/command/?command=reboot&pcId="
            + pcs.get(0).getId());
    assertThat(result.getResponse().getContentAsString()).isNotBlank();
    assertThat(result.getResponse().getContentType())
        .isEqualTo("application/json");

    pcRegistrationRepository.deleteAll();
    pcRepository.deleteAll();
  }

  @Test
  @SneakyThrows
  void getApplicationsCommandTest() {
    RestTemplate restTemplate = new RestTemplate();
    ResponseEntity<PCRegisterDto> responseEntity = restTemplate.getForEntity(
        "http://" + clientMachine.getHost() + ":"
            + clientMachine.getMappedPort(9876) + "/health",
        PCRegisterDto.class);

    pcService.register(responseEntity.getBody());

    List<PC> pcs = pcRepository.findAll();
    assertThat(pcs).hasSize(1).extracting(PC::getName)
        .containsExactly("MainPc");

    MvcResult result = request(
        "http://localhost:8080/command/?command=getApplications&pcId="
            + pcs.get(0).getId());
    assertThat(result.getResponse().getContentAsString()).isNotBlank();
    assertThat(result.getResponse().getContentType())
        .isEqualTo("application/json");

    pcRegistrationRepository.deleteAll();
    pcRepository.deleteAll();
  }

  @Test
  @SneakyThrows
  void customCommandTest() {
    RestTemplate restTemplate = new RestTemplate();
    ResponseEntity<PCRegisterDto> responseEntity = restTemplate.getForEntity(
        "http://" + clientMachine.getHost() + ":"
            + clientMachine.getMappedPort(9876) + "/health",
        PCRegisterDto.class);

    pcService.register(responseEntity.getBody());

    List<PC> pcs = pcRepository.findAll();
    assertThat(pcs).hasSize(1).extracting(PC::getName)
        .containsExactly("MainPc");

    MvcResult result = request(
        "http://localhost:8080/command/custom?command=ls&pcId="
            + pcs.get(0).getId());
    assertThat(result.getResponse().getContentAsString()).isNotBlank();
    assertThat(result.getResponse().getContentType())
        .isEqualTo("application/json");

    pcRegistrationRepository.deleteAll();
    pcRepository.deleteAll();
  }
}
