package com.lazydev.pc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.lazydev.pc.model.PCUptimeIntervalDto;
import com.lazydev.pc.model.PCUptimeReportDto;
import com.lazydev.pc.model.PCUptimeReportPcDto;
import com.lazydev.pc.service.PCUptimeReportService;
import com.lazydev.pc.service.PCUptimeReportXlsxService;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PCUptimeReportXlsxServiceTest {
  @Mock
  private PCUptimeReportService pcUptimeReportService;

  @Test
  void exportsUptimeReportToXlsx() throws IOException {
    LocalDateTime from = LocalDateTime.of(2026, 3, 24, 10, 0);
    LocalDateTime to = LocalDateTime.of(2026, 3, 24, 11, 0);
    PCUptimeReportDto report = new PCUptimeReportDto(
        5L,
        "class1",
        from,
        to,
        2,
        1,
        45L,
        List.of(new PCUptimeReportPcDto(
            101L,
            "pc-1",
            "10.0.0.10",
            "Windows",
            true,
            45L,
            1,
            from,
            to,
            List.of(new PCUptimeIntervalDto(from, to, 45L)))));

    when(pcUptimeReportService.buildForPcGroup(5L, from, to)).thenReturn(report);

    PCUptimeReportXlsxService service = new PCUptimeReportXlsxService(pcUptimeReportService);
    byte[] data = service.exportByGroup(5L, from, to);

    assertThat(data).isNotEmpty();
    assertThat(readZipEntry(data, "xl/workbook.xml")).contains("Сводка").contains("ПК").contains("Интервалы");
    assertThat(readZipEntry(data, "xl/worksheets/sheet1.xml"))
        .contains("class1")
        .contains("45");
    assertThat(readZipEntry(data, "xl/worksheets/sheet2.xml"))
        .contains("pc-1")
        .contains("10.0.0.10");
    assertThat(readZipEntry(data, "xl/worksheets/sheet3.xml"))
        .contains("2026-03-24 10:00")
        .contains("2026-03-24 11:00");
  }

  private String readZipEntry(byte[] bytes, String entryName) throws IOException {
    try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes), StandardCharsets.UTF_8)) {
      ZipEntry entry;
      while ((entry = zip.getNextEntry()) != null) {
        if (entryName.equals(entry.getName())) {
          return new String(zip.readAllBytes(), StandardCharsets.UTF_8);
        }
      }
    }
    throw new IllegalStateException("Entry not found: " + entryName);
  }
}
