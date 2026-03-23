package com.lazydev.program;

import static org.assertj.core.api.Assertions.assertThat;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCGroup;
import com.lazydev.pc.repository.PCGroupRepository;
import com.lazydev.pc.repository.PCRepository;
import com.lazydev.pc.service.PCService;
import com.lazydev.program.model.ProgramUpsertDto;
import com.lazydev.program.repository.ProgramRepository;
import com.lazydev.program.service.ProgramService;
import java.util.Arrays;
import java.util.List;
import lombok.SneakyThrows;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@Testcontainers
@SpringBootTest
class ProgramServiceTest {

  @Autowired
  private ProgramService programService;

  @Autowired
  private ProgramRepository programRepository;

  @Autowired
  private PCService pcService;

  @Autowired
  private PCRepository pcRepository;

  @Autowired
  private PCGroupRepository pcGroupRepository;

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

  @Test
  @SneakyThrows
  void replaceProgramsForPc() {
    PC pc = createPc("00:00:00:00:00:11");

    ProgramUpsertDto program1 = dto("coreutils", "9.5.0", "dpkg");
    ProgramUpsertDto program2 = dto("bash", "5.2.0", "dpkg");
    programService.upsertProgramsForPc(pc.getId(), Arrays.asList(program1, program2));

    assertThat(programRepository.findByPcId(pc.getId()))
        .hasSize(2);

    ProgramUpsertDto program3 = dto("curl", "8.5.0", "dpkg");
    programService.upsertProgramsForPc(pc.getId(), List.of(program3));

    assertThat(programRepository.findByPcId(pc.getId()))
        .hasSize(1)
        .extracting(p -> p.getName())
        .containsExactly("curl");

    programRepository.deleteAll();
    pcRepository.deleteAll();
    pcGroupRepository.deleteAll();
  }

  @Test
  @SneakyThrows
  void upsertProgramsTruncatesOverlongFieldsAndSkipsBlankEntries() {
    PC pc = createPc("00:00:00:00:00:12");

    ProgramUpsertDto longProgram = dto(
        "A".repeat(80),
        "1".repeat(70),
        "manual-source-name-that-is-way-too-long-for-the-current-schema-limit");
    ProgramUpsertDto blankProgram = dto("   ", "2.0", "manual");

    programService.upsertProgramsForPc(pc.getId(), List.of(longProgram, blankProgram));

    assertThat(programRepository.findByPcId(pc.getId()))
        .hasSize(1)
        .allSatisfy(program -> {
          assertThat(program.getName()).hasSize(64);
          assertThat(program.getVersion()).hasSize(64);
          assertThat(program.getInstallSource()).hasSize(64);
        });

    programRepository.deleteAll();
    pcRepository.deleteAll();
    pcGroupRepository.deleteAll();
  }

  @Test
  @SneakyThrows
  void getProgramsForPcRepairsCp866MojibakeNames() {
    PC pc = createPc("00:00:00:00:00:13");
    programRepository.save(new com.lazydev.program.model.Program(
        "╨б╤А╨╡╨┤╨░ ╨▓╤Л╨┐╨╛╨╗╨╜╨╡╨╜╨╕╤П Microsoft Edge WebView2 Runtime",
        "134.0.3124.72",
        "manual",
        pc));

    assertThat(programService.getProgramsForPc(pc.getId()))
        .hasSize(1)
        .extracting(p -> p.getName())
        .containsExactly("Среда выполнения Microsoft Edge WebView2 Runtime");

    assertThat(programRepository.findByPcId(pc.getId()))
        .hasSize(1)
        .extracting(p -> p.getName())
        .containsExactly("Среда выполнения Microsoft Edge WebView2 Runtime");

    programRepository.deleteAll();
    pcRepository.deleteAll();
    pcGroupRepository.deleteAll();
  }

  private PC createPc(String mac) {
    PCGroup group = pcGroupRepository.save(new PCGroup("group-" + mac));
    PC pc = new PC("pc", "192.168.0.2", mac, "Debian", true, group);
    return pcService.createPC(pc);
  }

  private ProgramUpsertDto dto(String name, String version, String source) {
    ProgramUpsertDto dto = new ProgramUpsertDto();
    dto.setName(name);
    dto.setVersion(version);
    dto.setInstallSource(source);
    return dto;
  }
}
