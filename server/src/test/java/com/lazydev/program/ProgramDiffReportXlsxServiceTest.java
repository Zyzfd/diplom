package com.lazydev.program;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.lazydev.program.model.ProgramDiffReportDto;
import com.lazydev.program.model.ProgramDiffReportPcDto;
import com.lazydev.program.model.ProgramDiffReportItemDto;
import com.lazydev.program.model.ProgramDiffReportVersionDto;
import com.lazydev.program.service.ProgramDiffReportService;
import com.lazydev.program.service.ProgramDiffReportXlsxService;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProgramDiffReportXlsxServiceTest {
  @Mock
  private ProgramDiffReportService programDiffReportService;

  @Test
  void exportsProgramDiffReportToXlsx() throws IOException {
    ProgramDiffReportDto report = new ProgramDiffReportDto(
        7L,
        "class1",
        2,
        1,
        1,
        0,
        0,
        List.of(
            new ProgramDiffReportPcDto(11L, "pc-a", "10.0.0.1", "Windows"),
            new ProgramDiffReportPcDto(12L, "pc-b", "10.0.0.2", "Windows")),
        List.of(new ProgramDiffReportItemDto(
            "Microsoft Edge",
            "winget",
            true,
            true,
            true,
            2,
            0,
            List.of(),
            true,
            "1.0",
            "1.0",
            List.of(new ProgramDiffReportVersionDto("1.0", 2, List.of(11L, 12L), "SINGLE")))));

    when(programDiffReportService.buildForPcGroup(7L)).thenReturn(report);

    ProgramDiffReportXlsxService service = new ProgramDiffReportXlsxService(programDiffReportService);
    byte[] data = service.exportByGroup(7L, "Edge", "identical");

    assertThat(data).isNotEmpty();
    assertThat(readZipEntry(data, "xl/workbook.xml")).contains("Сводка").contains("ПО").contains("Версии");
    assertThat(readZipEntry(data, "xl/worksheets/sheet1.xml"))
        .contains("class1")
        .contains("Только идентичные");
    assertThat(readZipEntry(data, "xl/worksheets/sheet2.xml"))
        .contains("Microsoft Edge")
        .contains("winget");
    assertThat(readZipEntry(data, "xl/worksheets/sheet3.xml"))
        .contains("pc-a")
        .contains("pc-b");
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
