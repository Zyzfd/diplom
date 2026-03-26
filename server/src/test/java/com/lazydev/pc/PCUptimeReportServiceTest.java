package com.lazydev.pc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCGroup;
import com.lazydev.pc.model.PCRegistration;
import com.lazydev.pc.model.PCUptimeReportDto;
import com.lazydev.pc.model.PCUptimeReportPcDto;
import com.lazydev.pc.repository.PCGroupNotFoundException;
import com.lazydev.pc.repository.PCGroupRepository;
import com.lazydev.pc.repository.PCRegistrationRepository;
import com.lazydev.pc.repository.PCRepository;
import com.lazydev.pc.service.PCService;
import com.lazydev.pc.service.PCUptimeReportService;
import java.time.LocalDateTime;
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
class PCUptimeReportServiceTest {

  @Autowired
  private PCUptimeReportService pcUptimeReportService;

  @Autowired
  private PCRegistrationRepository pcRegistrationRepository;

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
  void buildsUptimeReportByGroupAndDateTimeRange() {
    PCGroup group = pcGroupRepository.save(new PCGroup("group-uptime"));
    PC pc1 = pcService.createPC(new PC("pc-1", "10.0.0.1", "00:00:00:00:01:01", "Windows", true, group));
    PC pc2 = pcService.createPC(new PC("pc-2", "10.0.0.2", "00:00:00:00:01:02", "Windows", false, group));
    PC pc3 = pcService.createPC(new PC("pc-3", "10.0.0.3", "00:00:00:00:01:03", "Windows", false, group));

    pcRegistrationRepository.saveAll(List.of(
        new PCRegistration(pc1, LocalDateTime.of(2026, 3, 24, 10, 0), true),
        new PCRegistration(pc1, LocalDateTime.of(2026, 3, 24, 10, 15), true),
        new PCRegistration(pc1, LocalDateTime.of(2026, 3, 24, 10, 30), false),
        new PCRegistration(pc2, LocalDateTime.of(2026, 3, 24, 9, 55), true),
        new PCRegistration(pc2, LocalDateTime.of(2026, 3, 24, 10, 10), true),
        new PCRegistration(pc2, LocalDateTime.of(2026, 3, 24, 10, 25), true),
        new PCRegistration(pc2, LocalDateTime.of(2026, 3, 24, 10, 40), false)));

    PCUptimeReportDto report = pcUptimeReportService.buildForPcGroup(
        group.getId(),
        LocalDateTime.of(2026, 3, 24, 10, 0),
        LocalDateTime.of(2026, 3, 24, 11, 0));

    assertThat(report.getPcGroupId()).isEqualTo(group.getId());
    assertThat(report.getTotalPcCount()).isEqualTo(3);
    assertThat(report.getPcsWithActivityCount()).isEqualTo(2);
    assertThat(report.getTotalAliveMinutes()).isEqualTo(70);

    PCUptimeReportPcDto pc1Report = findPc(report.getPcs(), "pc-1");
    assertThat(pc1Report.getTotalAliveMinutes()).isEqualTo(30);
    assertThat(pc1Report.getIntervalCount()).isEqualTo(1);
    assertThat(pc1Report.getFirstSeenAt()).isEqualTo(LocalDateTime.of(2026, 3, 24, 10, 0));
    assertThat(pc1Report.getLastSeenAt()).isEqualTo(LocalDateTime.of(2026, 3, 24, 10, 30));
    assertThat(pc1Report.getIntervals()).hasSize(1);
    assertThat(pc1Report.getIntervals().getFirst().getAliveMinutes()).isEqualTo(30);

    PCUptimeReportPcDto pc2Report = findPc(report.getPcs(), "pc-2");
    assertThat(pc2Report.getTotalAliveMinutes()).isEqualTo(40);
    assertThat(pc2Report.getIntervalCount()).isEqualTo(1);
    assertThat(pc2Report.getFirstSeenAt()).isEqualTo(LocalDateTime.of(2026, 3, 24, 10, 0));
    assertThat(pc2Report.getLastSeenAt()).isEqualTo(LocalDateTime.of(2026, 3, 24, 10, 40));
    assertThat(pc2Report.getIntervals()).hasSize(1);
    assertThat(pc2Report.getIntervals().getFirst().getAliveMinutes()).isEqualTo(40);

    PCUptimeReportPcDto pc3Report = findPc(report.getPcs(), "pc-3");
    assertThat(pc3Report.getTotalAliveMinutes()).isZero();
    assertThat(pc3Report.getIntervals()).isEmpty();

    pcRegistrationRepository.deleteAll();
    pcRepository.deleteAll();
    pcGroupRepository.deleteAll();
  }

  @Test
  void throwsWhenGroupDoesNotExist() {
    assertThatThrownBy(() -> pcUptimeReportService.buildForPcGroup(
        999999L,
        LocalDateTime.of(2026, 3, 24, 10, 0),
        LocalDateTime.of(2026, 3, 24, 11, 0)))
        .isInstanceOf(PCGroupNotFoundException.class)
        .hasMessageContaining("999999");
  }

  private PCUptimeReportPcDto findPc(List<PCUptimeReportPcDto> items, String name) {
    return items.stream()
        .filter(item -> item.getPcName().equals(name))
        .findFirst()
        .orElseThrow();
  }
}
