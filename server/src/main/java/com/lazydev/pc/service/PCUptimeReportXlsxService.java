package com.lazydev.pc.service;

import com.lazydev.pc.model.PCUptimeIntervalDto;
import com.lazydev.pc.model.PCUptimeReportDto;
import com.lazydev.pc.model.PCUptimeReportPcDto;
import com.lazydev.util.xlsx.SimpleXlsxWorkbook;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class PCUptimeReportXlsxService {
  private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

  private final PCUptimeReportService pcUptimeReportService;

  public PCUptimeReportXlsxService(PCUptimeReportService pcUptimeReportService) {
    this.pcUptimeReportService = pcUptimeReportService;
  }

  public byte[] exportByGroup(Long pcGroupId, LocalDateTime dateFrom, LocalDateTime dateTo) {
    PCUptimeReportDto report = pcUptimeReportService.buildForPcGroup(pcGroupId, dateFrom, dateTo);
    return new SimpleXlsxWorkbook()
        .addSheet("Сводка", buildSummaryRows(report))
        .addSheet("ПК", buildPcRows(report))
        .addSheet("Интервалы", buildIntervalRows(report))
        .toByteArray();
  }

  private List<List<Object>> buildSummaryRows(PCUptimeReportDto report) {
    List<List<Object>> rows = new ArrayList<>();
    rows.add(row("Отчет", "Время работы ПК"));
    rows.add(row("Группа ПК", report.getPcGroupName()));
    rows.add(row("ID группы", report.getPcGroupId()));
    rows.add(row("Период с", formatDateTime(report.getDateFrom())));
    rows.add(row("Период по", formatDateTime(report.getDateTo())));
    rows.add(row("Компьютеров в группе", report.getTotalPcCount()));
    rows.add(row("ПК с активностью", report.getPcsWithActivityCount()));
    rows.add(row("Суммарно онлайн, мин", report.getTotalAliveMinutes()));
    rows.add(row("Суммарно онлайн", formatMinutes(report.getTotalAliveMinutes())));
    return rows;
  }

  private List<List<Object>> buildPcRows(PCUptimeReportDto report) {
    List<List<Object>> rows = new ArrayList<>();
    rows.add(row(
        "ID ПК",
        "Имя ПК",
        "IP",
        "ОС",
        "Сейчас онлайн",
        "Онлайн, мин",
        "Онлайн",
        "Интервалов",
        "Первое появление",
        "Последнее появление"));

    for (PCUptimeReportPcDto item : report.getPcs()) {
      rows.add(row(
          item.getPcId(),
          item.getPcName(),
          item.getIp(),
          item.getOs(),
          Boolean.TRUE.equals(item.getCurrentlyAlive()) ? "Да" : "Нет",
          item.getTotalAliveMinutes(),
          formatMinutes(item.getTotalAliveMinutes()),
          item.getIntervalCount(),
          formatDateTime(item.getFirstSeenAt()),
          formatDateTime(item.getLastSeenAt())));
    }
    return rows;
  }

  private List<List<Object>> buildIntervalRows(PCUptimeReportDto report) {
    List<List<Object>> rows = new ArrayList<>();
    rows.add(row("ID ПК", "Имя ПК", "Начало", "Конец", "Онлайн, мин", "Онлайн"));
    for (PCUptimeReportPcDto pc : report.getPcs()) {
      for (PCUptimeIntervalDto interval : pc.getIntervals()) {
        rows.add(row(
            pc.getPcId(),
            pc.getPcName(),
            formatDateTime(interval.getStartedAt()),
            formatDateTime(interval.getEndedAt()),
            interval.getAliveMinutes(),
            formatMinutes(interval.getAliveMinutes())));
      }
    }
    return rows;
  }

  private String formatDateTime(LocalDateTime value) {
    return value == null ? "—" : DATE_TIME_FORMAT.format(value);
  }

  private String formatMinutes(Long minutes) {
    if (minutes == null || minutes == 0) {
      return "0 мин";
    }
    long hours = minutes / 60;
    long restMinutes = minutes % 60;
    if (hours == 0) {
      return restMinutes + " мин";
    }
    if (restMinutes == 0) {
      return hours + " ч";
    }
    return hours + " ч " + restMinutes + " мин";
  }

  private List<Object> row(Object... values) {
    return new ArrayList<>(Arrays.asList(values));
  }
}
