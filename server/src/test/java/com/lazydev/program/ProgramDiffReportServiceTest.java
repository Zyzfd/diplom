package com.lazydev.program;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCGroup;
import com.lazydev.pc.repository.PCGroupNotFoundException;
import com.lazydev.pc.repository.PCGroupRepository;
import com.lazydev.pc.repository.PCRepository;
import com.lazydev.pc.service.PCService;
import com.lazydev.program.model.Program;
import com.lazydev.program.model.ProgramDiffReportDto;
import com.lazydev.program.model.ProgramDiffReportItemDto;
import com.lazydev.program.repository.ProgramRepository;
import com.lazydev.program.service.ProgramDiffReportService;
import java.util.List;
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
class ProgramDiffReportServiceTest {

  @Autowired
  private ProgramDiffReportService programDiffReportService;

  @Autowired
  private ProgramRepository programRepository;

  @Autowired
  private PCRepository pcRepository;

  @Autowired
  private PCGroupRepository pcGroupRepository;

  @Autowired
  private PCService pcService;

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
  void buildsDiffReportByGroup() {
    PCGroup group = pcGroupRepository.save(new PCGroup("group-report"));
    PC pc1 = pcService.createPC(new PC("pc-1", "10.0.0.1", "00:00:00:00:00:11", "Debian", true, group));
    PC pc2 = pcService.createPC(new PC("pc-2", "10.0.0.2", "00:00:00:00:00:12", "Debian", true, group));
    PC pc3 = pcService.createPC(new PC("pc-3", "10.0.0.3", "00:00:00:00:00:13", "Debian", true, group));

    programRepository.save(new Program("bash", "5.2.0", "dpkg", pc1));
    programRepository.save(new Program("bash", "5.2.0", "dpkg", pc2));
    programRepository.save(new Program("bash", "5.2.0", "dpkg", pc3));

    programRepository.save(new Program("curl", "8.5.0", "dpkg", pc1));
    programRepository.save(new Program("curl", "8.4.0", "dpkg", pc2));
    programRepository.save(new Program("curl", "8.4.0", "dpkg", pc3));

    programRepository.save(new Program("htop", "3.2.2", "dpkg", pc1));
    programRepository.save(new Program("git", "2.46.1", "dpkg", pc1));
    programRepository.save(new Program("git", "2.45.0", "pacman", pc2));

    ProgramDiffReportDto report = programDiffReportService.buildForPcGroup(group.getId());

    assertThat(report.getTotalPcCount()).isEqualTo(3);
    assertThat(report.getTotalProgramKeys()).isEqualTo(5);
    assertThat(report.getIdenticalProgramKeys()).isEqualTo(1);
    assertThat(report.getSameProgramDifferentVersionKeys()).isEqualTo(1);
    assertThat(report.getPartiallyInstalledProgramKeys()).isEqualTo(3);

    ProgramDiffReportItemDto curl = findItem(report.getPrograms(), "curl", "dpkg");
    assertThat(curl.getInstalledOnAllPcs()).isTrue();
    assertThat(curl.getSameVersionOnInstalledPcs()).isFalse();
    assertThat(curl.getOldestVersion()).isEqualTo("8.4.0");
    assertThat(curl.getNewestVersion()).isEqualTo("8.5.0");

    ProgramDiffReportItemDto htop = findItem(report.getPrograms(), "htop", "dpkg");
    assertThat(htop.getInstalledOnAllPcs()).isFalse();
    assertThat(htop.getMissingPcCount()).isEqualTo(2);

    programRepository.deleteAll();
    pcRepository.deleteAll();
    pcGroupRepository.deleteAll();
  }

  @Test
  void throwsWhenGroupDoesNotExist() {
    assertThatThrownBy(() -> programDiffReportService.buildForPcGroup(999999L))
        .isInstanceOf(PCGroupNotFoundException.class)
        .hasMessageContaining("999999");
  }

  private ProgramDiffReportItemDto findItem(List<ProgramDiffReportItemDto> items, String name,
      String source) {
    return items.stream()
        .filter(item -> item.getName().equals(name) && item.getInstallSource().equals(source))
        .findFirst()
        .orElseThrow();
  }
}
