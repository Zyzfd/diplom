package com.lazydev.pc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lazydev.command.service.CommandService;
import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCRegistration;
import com.lazydev.pc.repository.MacNotFoundException;
import com.lazydev.pc.repository.PCRegistrationRepository;
import com.lazydev.pc.repository.PCRepository;
import com.lazydev.program.model.ProgramUpsertDto;
import com.lazydev.program.repository.ProgramRepository;
import com.lazydev.program.service.ProgramService;
import java.util.Arrays;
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
  private ProgramService programService;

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
  }

  String pcJson = "{\"name\": \"name\", \"ip\": \"192.168.0.1\", \"mac\": \"00:00:00:00:00:00\", \"os\":"
      + " \"Debian\", \"alive\": true, \"pcGroup\": \"group1\"}";

  private void stubProgramsUpsert() {
    doAnswer(invocation -> {
      Long pcId = invocation.getArgument(1);
      ProgramUpsertDto program1 = new ProgramUpsertDto();
      program1.setName("coreutils");
      program1.setVersion("9.5.0");
      program1.setInstallSource("dpkg");
      ProgramUpsertDto program2 = new ProgramUpsertDto();
      program2.setName("bash");
      program2.setVersion("5.2.0");
      program2.setInstallSource("dpkg");
      programService.upsertProgramsForPc(pcId, Arrays.asList(program1, program2));
      return "{\"result\":\"[]\"}";
    }).when(commandService).operateCommand(eq("getApplications"), anyLong());
  }

  @SneakyThrows
  MvcResult requestRegisterPc() {
    return mvc
        .perform(post("http://localhost:8080/registration/")
            .contentType(MediaType.APPLICATION_JSON)
            .accept(MediaType.APPLICATION_JSON).content(pcJson))
        .andExpect(status().is2xxSuccessful()).andReturn();
  }

  @Test
  @SneakyThrows
  void createPcByRegister() {
    stubProgramsUpsert();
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

    assertThat(programRepository.findByPcId(pc.getId()))
        .hasSize(2)
        .extracting(p -> p.getInstallSource())
        .containsOnly("dpkg");

    verify(commandService).operateCommand("getApplications", pc.getId());

    programRepository.deleteAll();
    pcRegistrationRepository.deleteAll();
    pcRepository.deleteAll();
  }

  @Test
  @SneakyThrows
  void newRegistrationExistentPc() {
    stubProgramsUpsert();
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
    programRepository.deleteAll();
  }
}
