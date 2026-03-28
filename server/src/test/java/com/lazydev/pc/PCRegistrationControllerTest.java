package com.lazydev.pc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lazydev.command.service.CommandService;
import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCRegistration;
import com.lazydev.pc.repository.MacNotFoundException;
import com.lazydev.pc.repository.PCGroupRepository;
import com.lazydev.pc.repository.PCRegistrationRepository;
import com.lazydev.pc.repository.PCRepository;
import com.lazydev.program.repository.ProgramRepository;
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
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("PCRegistrationControllerTest")
class PCRegistrationControllerTest {

  @Autowired
  private MockMvc mvc;

  @Autowired
  private PCRepository pcRepository;

  @Autowired
  private PCRegistrationRepository pcRegistrationRepository;

  @Autowired
  private ProgramRepository programRepository;

  @Autowired
  private PCGroupRepository pcGroupRepository;

  @Autowired
  private UserRepository userRepository;

  @Autowired
  private UserService userService;

  @Autowired
  private AuthTokenService authTokenService;

  @MockBean
  private CommandService commandService;

  @Container
  private static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(
      DockerImageName
          .parse("harbor.zyzf.space/dockerhub/library/postgres:16-alpine")
          .asCompatibleSubstituteFor("postgres"));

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

  String pcJson = "{\"name\": \"name\", \"ip\": \"192.168.0.1\", \"mac\": \"00:00:00:00:00:00\", \"os\":"
      + " \"Debian\", \"alive\": true, \"pcGroup\": \"group1\"}";

  String secondPcJson = "{\"name\": \"name2\", \"ip\": \"192.168.0.2\", \"mac\": \"00:00:00:00:00:01\", \"os\":"
      + " \"Debian\", \"alive\": true, \"pcGroup\": \"group1\"}";

  String customPortPcJson = "{\"name\": \"name3\", \"ip\": \"192.168.0.3\", \"mac\": \"00:00:00:00:00:02\", \"os\":"
      + " \"Debian\", \"alive\": true, \"pcGroup\": \"group1\", \"clientPort\": 12345}";

  @SneakyThrows
  MvcResult requestRegisterPc() {
    return requestRegisterPc(pcJson);
  }

  @SneakyThrows
  MvcResult requestRegisterPc(String payload) {
    return mvc
        .perform(post("http://localhost:8080/registration/")
            .contentType(MediaType.APPLICATION_JSON)
            .accept(MediaType.APPLICATION_JSON).content(payload))
        .andExpect(status().is2xxSuccessful()).andReturn();
  }

  @Test
  @SneakyThrows
  void createPcByRegister() {
    requestRegisterPc();
    PC pc = pcRepository.findOneByMacIgnoreCase("00:00:00:00:00:00")
        .orElseThrow(() -> new MacNotFoundException("00:00:00:00:00:00"));

    assertThat(pc).isEqualTo(
        new PC(pc.getId(), "name", "192.168.0.1", "00:00:00:00:00:00", "Debian",
            true, pc.getRegistrationDate(), pc.getIsUpdate(), pc.getPcGroup()));

    List<PCRegistration> pcRegistrations = pcRegistrationRepository
        .findByPc(pc);

    assertThat(pcRegistrations).hasSize(1).extracting(PCRegistration::getPc)
        .containsExactly(pc);

    pcRegistrationRepository.deleteAll();
    pcRepository.deleteAll();
  }

  @Test
  @SneakyThrows
  void newRegistrationExistentPc() {
    requestRegisterPc();
    requestRegisterPc();

    List<PC> pcs = pcRepository.findAll();

    PC pc = pcRepository.findOneByMacIgnoreCase("00:00:00:00:00:00")
        .orElseThrow(() -> new MacNotFoundException("00:00:00:00:00:00"));

    assertThat(pcs).hasSize(1).extracting(PC::getMac)
        .containsExactly("00:00:00:00:00:00");

    List<PCRegistration> pcRegistrations = pcRegistrationRepository
        .findByPc(pc);

    assertThat(pcRegistrations).hasSize(2).extracting(PCRegistration::getPc)
        .containsExactlyInAnyOrder(pc, pc);

    pcRegistrationRepository.deleteAll();
    pcRepository.deleteAll();
  }

  @Test
  @SneakyThrows
  void deletePcByEndpoint() {
    requestRegisterPc();

    PC pc = pcRepository.findOneByMacIgnoreCase("00:00:00:00:00:00")
        .orElseThrow(() -> new MacNotFoundException("00:00:00:00:00:00"));

    mvc.perform(delete("http://localhost:8080/pc/" + pc.getId())
        .header("Authorization", authorizationHeader()))
        .andExpect(status().is2xxSuccessful());

    assertThat(pcRepository.findAll()).isEmpty();
    assertThat(pcRegistrationRepository.findAll()).isEmpty();
    assertThat(programRepository.findAll()).isEmpty();
  }

  @Test
  @SneakyThrows
  void deleteGroupByEndpoint() {
    requestRegisterPc(pcJson);
    requestRegisterPc(secondPcJson);

    Long groupId = pcGroupRepository.findAll().getFirst().getId();

    mvc.perform(delete("http://localhost:8080/pc/groups/" + groupId)
        .header("Authorization", authorizationHeader()))
        .andExpect(status().is2xxSuccessful());

    assertThat(pcRepository.findAll()).isEmpty();
    assertThat(pcRegistrationRepository.findAll()).isEmpty();
    assertThat(programRepository.findAll()).isEmpty();
    assertThat(pcGroupRepository.findAll()).isEmpty();
  }

  @Test
  @SneakyThrows
  void registrationPersistsClientPort() {
    requestRegisterPc(customPortPcJson);

    PC pc = pcRepository.findOneByMacIgnoreCase("00:00:00:00:00:02")
        .orElseThrow(() -> new MacNotFoundException("00:00:00:00:00:02"));

    assertThat(pc.getClientPort()).isEqualTo(12345);

    pcRegistrationRepository.deleteAll();
    pcRepository.deleteAll();
  }
}
