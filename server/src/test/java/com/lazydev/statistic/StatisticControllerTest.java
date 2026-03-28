package com.lazydev.statistic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCGroup;
import com.lazydev.pc.repository.PCGroupRepository;
import com.lazydev.pc.repository.PCRegistrationRepository;
import com.lazydev.pc.repository.PCRepository;
import com.lazydev.auth.service.AuthTokenService;
import com.lazydev.user.model.User;
import com.lazydev.user.repository.UserRepository;
import com.lazydev.user.service.UserService;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import lombok.SneakyThrows;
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

  @Autowired
  private PCGroupRepository pcGroupRepository;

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
  void registerStatisticTest() {
    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    MvcResult result = request(
        "http://localhost:8080/statistic/register?dateFrom="
            + LocalDate.now().format(formatter) + "&dateTo="
            + LocalDate.now().format(formatter));

    assertThat(result.getResponse().getContentAsString()).isNotBlank();

    pcRegistrationRepository.deleteAll();
    pcRepository.deleteAll();
  }

  @Test
  @SneakyThrows
  void aliveStatisticTest() {
    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    MvcResult result = request("http://localhost:8080/statistic/alive?dateFrom="
        + LocalDate.now().format(formatter) + "&dateTo="
        + LocalDate.now().format(formatter));

    assertThat(result.getResponse().getContentAsString()).isNotBlank();

    pcRegistrationRepository.deleteAll();
    pcRepository.deleteAll();
  }

  @Test
  @SneakyThrows
  void getAllPCsByGroupsTest() {
    List<PCGroup> pcGroups = pcGroupRepository.findAll();
    MvcResult result = request("http://localhost:8080/statistic/groups");

    assertThat(result.getResponse().getContentAsString())
        .isEqualTo(new ObjectMapper().writeValueAsString(pcGroups));

    pcRegistrationRepository.deleteAll();
    pcRepository.deleteAll();
  }

  @Test
  @SneakyThrows
  void getAllPCsTest() {
    List<PC> pcs = pcRepository.findAll();
    MvcResult result = request("http://localhost:8080/statistic/");

    assertThat(result.getResponse().getContentAsString())
        .isEqualTo(new ObjectMapper().writeValueAsString(pcs));

    pcRegistrationRepository.deleteAll();
    pcRepository.deleteAll();
  }

  @Test
  @SneakyThrows
  void getPCByIdTest() {
    List<PC> pcs = pcRepository.findAll();
    MvcResult result = request("http://localhost:8080/statistic/");

    assertThat(result.getResponse().getContentAsString())
        .isEqualTo(new ObjectMapper().writeValueAsString(pcs));

    pcRegistrationRepository.deleteAll();
    pcRepository.deleteAll();
  }
}
