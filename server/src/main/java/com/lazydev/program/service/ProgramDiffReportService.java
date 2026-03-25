package com.lazydev.program.service;

import com.lazydev.pc.model.PC;
import com.lazydev.pc.model.PCGroup;
import com.lazydev.pc.repository.PCGroupNotFoundException;
import com.lazydev.pc.repository.PCGroupRepository;
import com.lazydev.pc.repository.PCRepository;
import com.lazydev.program.model.Program;
import com.lazydev.program.model.ProgramDiffReportDto;
import com.lazydev.program.model.ProgramDiffReportItemDto;
import com.lazydev.program.model.ProgramDiffReportPcDto;
import com.lazydev.program.model.ProgramDiffReportVersionDto;
import com.lazydev.program.repository.ProgramRepository;
import jakarta.transaction.Transactional;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ProgramDiffReportService {
  private static final Pattern VERSION_TOKEN_PATTERN = Pattern.compile("[0-9]+|[A-Za-z]+");

  private final PCGroupRepository pcGroupRepository;
  private final PCRepository pcRepository;
  private final ProgramRepository programRepository;

  @Transactional
  public ProgramDiffReportDto buildForPcGroup(Long pcGroupId) {
    PCGroup pcGroup = pcGroupRepository.findById(pcGroupId)
        .orElseThrow(() -> new PCGroupNotFoundException(pcGroupId));
    List<PC> pcs = pcRepository.findByPcGroup_IdOrderByName(pcGroupId);

    List<ProgramDiffReportPcDto> pcDtos = new ArrayList<>();
    List<Long> allPcIds = new ArrayList<>();
    for (PC pc : pcs) {
      pcDtos.add(new ProgramDiffReportPcDto(pc.getId(), pc.getName(), pc.getIp(), pc.getOs()));
      allPcIds.add(pc.getId());
    }

    Map<ProgramKey, ProgramAggregate> groupedPrograms = new HashMap<>();
    for (Program program : programRepository.findByPcPcGroup_Id(pcGroupId)) {
      ProgramKey key = new ProgramKey(normalize(program.getName()), normalize(program.getInstallSource()));
      ProgramAggregate aggregate = groupedPrograms.get(key);
      if (aggregate == null) {
        aggregate = new ProgramAggregate(program.getName().trim(), program.getInstallSource().trim());
        groupedPrograms.put(key, aggregate);
      }
      aggregate.versionsByPcId
          .computeIfAbsent(program.getPc().getId(), id -> new LinkedHashSet<>())
          .add(program.getVersion().trim());
    }

    List<ProgramDiffReportItemDto> items = new ArrayList<>();
    int identicalKeys = 0;
    int differentVersionKeys = 0;
    int partiallyInstalledKeys = 0;
    int totalPcCount = pcs.size();

    for (ProgramAggregate aggregate : groupedPrograms.values()) {
      List<Long> installedPcIds = new ArrayList<>(aggregate.versionsByPcId.keySet());
      Collections.sort(installedPcIds);

      List<Long> missingPcIds = new ArrayList<>(allPcIds);
      missingPcIds.removeAll(installedPcIds);

      Map<String, Set<Long>> versionToPcIds = new HashMap<>();
      for (Map.Entry<Long, Set<String>> entry : aggregate.versionsByPcId.entrySet()) {
        Long pcId = entry.getKey();
        for (String version : entry.getValue()) {
          versionToPcIds.computeIfAbsent(version, v -> new LinkedHashSet<>()).add(pcId);
        }
      }

      List<String> uniqueVersions = new ArrayList<>(versionToPcIds.keySet());
      uniqueVersions.sort(this::compareVersions);

      boolean installedOnAllPcs = installedPcIds.size() == totalPcCount;
      boolean sameVersionOnInstalledPcs = uniqueVersions.size() <= 1;
      boolean identicalAcrossGroup = installedOnAllPcs && sameVersionOnInstalledPcs;
      boolean versionOrderDetermined = true;
      String oldestVersion = uniqueVersions.isEmpty() ? null : uniqueVersions.getFirst();
      String newestVersion = uniqueVersions.isEmpty() ? null : uniqueVersions.getLast();

      List<ProgramDiffReportVersionDto> versionDtos = new ArrayList<>();
      for (String version : uniqueVersions) {
        List<Long> versionPcIds = new ArrayList<>(versionToPcIds.get(version));
        Collections.sort(versionPcIds);
        versionDtos.add(new ProgramDiffReportVersionDto(
            version,
            versionPcIds.size(),
            versionPcIds,
            resolveVersionPosition(version, oldestVersion, newestVersion, uniqueVersions.size())));
      }

      if (identicalAcrossGroup) {
        identicalKeys++;
      }
      if (uniqueVersions.size() > 1) {
        differentVersionKeys++;
      }
      if (!installedOnAllPcs) {
        partiallyInstalledKeys++;
      }

      items.add(new ProgramDiffReportItemDto(
          aggregate.name,
          aggregate.installSource,
          installedOnAllPcs,
          sameVersionOnInstalledPcs,
          identicalAcrossGroup,
          installedPcIds.size(),
          missingPcIds.size(),
          missingPcIds,
          versionOrderDetermined,
          oldestVersion,
          newestVersion,
          versionDtos));
    }

    items.sort(Comparator.comparing(ProgramDiffReportItemDto::getName, String.CASE_INSENSITIVE_ORDER)
        .thenComparing(ProgramDiffReportItemDto::getInstallSource, String.CASE_INSENSITIVE_ORDER));

    return new ProgramDiffReportDto(
        pcGroupId,
        pcGroup.getName(),
        totalPcCount,
        items.size(),
        identicalKeys,
        differentVersionKeys,
        partiallyInstalledKeys,
        pcDtos,
        items);
  }

  private String normalize(String value) {
    return value == null ? "" : value.trim().toLowerCase();
  }

  private String resolveVersionPosition(String version, String oldestVersion, String newestVersion,
      int uniqueVersionCount) {
    if (uniqueVersionCount <= 1) {
      return "SINGLE";
    }
    if (version.equals(newestVersion)) {
      return "NEWEST";
    }
    if (version.equals(oldestVersion)) {
      return "OLDEST";
    }
    return "MIDDLE";
  }

  private int compareVersions(String left, String right) {
    if (left.equals(right)) {
      return 0;
    }

    List<String> leftTokens = extractVersionTokens(left);
    List<String> rightTokens = extractVersionTokens(right);
    int max = Math.max(leftTokens.size(), rightTokens.size());
    for (int i = 0; i < max; i++) {
      String l = i < leftTokens.size() ? leftTokens.get(i) : "";
      String r = i < rightTokens.size() ? rightTokens.get(i) : "";
      if (l.equals(r)) {
        continue;
      }
      if (l.isEmpty()) {
        return -1;
      }
      if (r.isEmpty()) {
        return 1;
      }

      boolean lNumeric = isNumeric(l);
      boolean rNumeric = isNumeric(r);
      if (lNumeric && rNumeric) {
        int compare = new BigInteger(l).compareTo(new BigInteger(r));
        if (compare != 0) {
          return compare;
        }
        continue;
      }
      if (lNumeric) {
        return 1;
      }
      if (rNumeric) {
        return -1;
      }
      int compare = l.compareToIgnoreCase(r);
      if (compare != 0) {
        return compare;
      }
    }
    return left.compareToIgnoreCase(right);
  }

  private List<String> extractVersionTokens(String version) {
    List<String> tokens = new ArrayList<>();
    Matcher matcher = VERSION_TOKEN_PATTERN.matcher(version);
    while (matcher.find()) {
      tokens.add(matcher.group());
    }
    if (tokens.isEmpty()) {
      tokens.add(version);
    }
    return tokens;
  }

  private boolean isNumeric(String token) {
    for (int i = 0; i < token.length(); i++) {
      if (!Character.isDigit(token.charAt(i))) {
        return false;
      }
    }
    return !token.isEmpty();
  }

  private record ProgramKey(String normalizedName, String normalizedInstallSource) {
  }

  @AllArgsConstructor
  private static class ProgramAggregate {
    private String name;
    private String installSource;
    private Map<Long, Set<String>> versionsByPcId = new HashMap<>();

    private ProgramAggregate(String name, String installSource) {
      this.name = name;
      this.installSource = installSource;
      this.versionsByPcId = new HashMap<>();
    }
  }
}
