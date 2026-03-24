package com.lazydev.program.service;

import com.lazydev.program.model.ProgramDiffReportDto;
import com.lazydev.program.model.ProgramDiffReportItemDto;
import com.lazydev.program.model.ProgramDiffReportPcDto;
import com.lazydev.program.model.ProgramDiffReportVersionDto;
import com.lazydev.util.xlsx.SimpleXlsxWorkbook;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ProgramDiffReportXlsxService {
  private final ProgramDiffReportService programDiffReportService;

  public byte[] exportByGroup(Long pcGroupId, String search, String statusFilter) {
    ProgramDiffReportDto report = programDiffReportService.buildForPcGroup(pcGroupId);
    List<ProgramDiffReportItemDto> filteredPrograms = filterPrograms(report.getPrograms(), search, statusFilter);
    Map<Long, String> pcNamesById = report.getPcs().stream()
        .collect(Collectors.toMap(ProgramDiffReportPcDto::getId, ProgramDiffReportPcDto::getName));

    return new SimpleXlsxWorkbook()
        .addSheet("Сводка", buildSummaryRows(report, filteredPrograms.size(), search, statusFilter))
        .addSheet("ПО", buildProgramRows(report, filteredPrograms, pcNamesById))
        .addSheet("Версии", buildVersionRows(filteredPrograms, pcNamesById))
        .toByteArray();
  }

  private List<ProgramDiffReportItemDto> filterPrograms(List<ProgramDiffReportItemDto> items, String search,
      String statusFilter) {
    String normalizedSearch = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
    String normalizedStatus = statusFilter == null ? "all" : statusFilter.trim().toLowerCase(Locale.ROOT);
    return items.stream()
        .filter(item -> matchesStatus(item, normalizedStatus))
        .filter(item -> matchesSearch(item, normalizedSearch))
        .toList();
  }

  private boolean matchesStatus(ProgramDiffReportItemDto item, String statusFilter) {
    return switch (statusFilter) {
      case "identical" -> Boolean.TRUE.equals(item.getIdenticalAcrossGroup());
      case "version_diff" -> !Boolean.TRUE.equals(item.getSameVersionOnInstalledPcs());
      case "partial" -> !Boolean.TRUE.equals(item.getInstalledOnAllPcs());
      default -> true;
    };
  }

  private boolean matchesSearch(ProgramDiffReportItemDto item, String search) {
    if (search.isBlank()) {
      return true;
    }
    return safe(item.getName()).toLowerCase(Locale.ROOT).contains(search)
        || safe(item.getInstallSource()).toLowerCase(Locale.ROOT).contains(search);
  }

  private List<List<Object>> buildSummaryRows(ProgramDiffReportDto report, int filteredCount, String search,
      String statusFilter) {
    List<List<Object>> rows = new ArrayList<>();
    rows.add(row("Отчет", "Отчет по ПО"));
    rows.add(row("Группа ПК", report.getPcGroupName()));
    rows.add(row("ID группы", report.getPcGroupId()));
    rows.add(row("Компьютеров в группе", report.getTotalPcCount()));
    rows.add(row("Уникальных ключей ПО", report.getTotalProgramKeys()));
    rows.add(row("Полностью идентичные", report.getIdenticalProgramKeys()));
    rows.add(row("Разные версии", report.getSameProgramDifferentVersionKeys()));
    rows.add(row("Частично установленные", report.getPartiallyInstalledProgramKeys()));
    rows.add(row("Строк после фильтра", filteredCount));
    rows.add(row("Поиск", search == null || search.isBlank() ? "—" : search.trim()));
    rows.add(row("Фильтр статуса", statusFilterLabel(statusFilter)));
    rows.add(row());
    rows.add(row("ПК в группе"));
    rows.add(row("ID", "Имя", "IP", "ОС"));
    for (ProgramDiffReportPcDto pc : report.getPcs()) {
      rows.add(row(pc.getId(), pc.getName(), pc.getIp(), pc.getOs()));
    }
    return rows;
  }

  private List<List<Object>> buildProgramRows(ProgramDiffReportDto report, List<ProgramDiffReportItemDto> items,
      Map<Long, String> pcNamesById) {
    List<List<Object>> rows = new ArrayList<>();
    rows.add(row(
        "ПО",
        "Источник",
        "Установлено на всех ПК",
        "Идентично по группе",
        "Одинаковая версия на установленных ПК",
        "Установлено, ПК",
        "Всего ПК в группе",
        "Отсутствует, ПК",
        "Отсутствует на ПК",
        "Старая версия",
        "Новая версия",
        "Версий найдено",
        "Статус"));

    for (ProgramDiffReportItemDto item : items) {
      rows.add(row(
          item.getName(),
          item.getInstallSource(),
          yesNo(item.getInstalledOnAllPcs()),
          yesNo(item.getIdenticalAcrossGroup()),
          yesNo(item.getSameVersionOnInstalledPcs()),
          item.getInstalledPcCount(),
          report.getTotalPcCount(),
          item.getMissingPcCount(),
          joinPcNames(item.getMissingPcIds(), pcNamesById),
          safe(item.getOldestVersion()),
          safe(item.getNewestVersion()),
          item.getVersions().size(),
          statusText(item)));
    }
    return rows;
  }

  private List<List<Object>> buildVersionRows(List<ProgramDiffReportItemDto> items, Map<Long, String> pcNamesById) {
    List<List<Object>> rows = new ArrayList<>();
    rows.add(row("ПО", "Источник", "Версия", "Позиция", "ПК с версией", "Список ПК"));
    for (ProgramDiffReportItemDto item : items) {
      for (ProgramDiffReportVersionDto version : item.getVersions()) {
        rows.add(row(
            item.getName(),
            item.getInstallSource(),
            safe(version.getVersion()),
            positionLabel(version.getPosition()),
            version.getPcCount(),
            joinPcNames(version.getPcIds(), pcNamesById)));
      }
    }
    return rows;
  }

  private String statusText(ProgramDiffReportItemDto item) {
    List<String> parts = new ArrayList<>();
    if (Boolean.TRUE.equals(item.getIdenticalAcrossGroup())) {
      parts.add("Идентично");
    } else {
      parts.add("Не идентично");
    }
    if (!Boolean.TRUE.equals(item.getSameVersionOnInstalledPcs())) {
      parts.add("Разные версии");
    }
    if (!Boolean.TRUE.equals(item.getInstalledOnAllPcs())) {
      parts.add("Частично");
    }
    return String.join(", ", parts);
  }

  private String statusFilterLabel(String statusFilter) {
    String normalized = statusFilter == null ? "all" : statusFilter.trim().toLowerCase(Locale.ROOT);
    return switch (normalized) {
      case "identical" -> "Только идентичные";
      case "version_diff" -> "Только разные версии";
      case "partial" -> "Только частично установленные";
      default -> "Все";
    };
  }

  private String positionLabel(String position) {
    if ("NEWEST".equals(position)) {
      return "Новая";
    }
    if ("OLDEST".equals(position)) {
      return "Старая";
    }
    if ("MIDDLE".equals(position)) {
      return "Средняя";
    }
    return "Одна";
  }

  private String joinPcNames(List<Long> ids, Map<Long, String> pcNamesById) {
    if (ids == null || ids.isEmpty()) {
      return "—";
    }
    return ids.stream()
        .map(id -> pcNamesById.getOrDefault(id, "#" + id))
        .collect(Collectors.joining(", "));
  }

  private String yesNo(Boolean value) {
    return Boolean.TRUE.equals(value) ? "Да" : "Нет";
  }

  private String safe(String value) {
    return value == null || value.isBlank() ? "—" : value;
  }

  private List<Object> row(Object... values) {
    return new ArrayList<>(Arrays.asList(values));
  }
}
