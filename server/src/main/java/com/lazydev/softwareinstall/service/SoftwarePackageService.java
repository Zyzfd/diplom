package com.lazydev.softwareinstall.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lazydev.softwareinstall.model.SoftwarePackage;
import com.lazydev.softwareinstall.model.SoftwarePackageCreateLinuxRepositoryDto;
import com.lazydev.softwareinstall.model.SoftwarePackageCreateWingetDto;
import com.lazydev.softwareinstall.model.SoftwarePackageDto;
import com.lazydev.softwareinstall.model.SoftwarePackageType;
import com.lazydev.softwareinstall.model.SoftwarePackageWindowsArchiveConfigDto;
import com.lazydev.softwareinstall.repository.SoftwarePackageRepository;
import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
@Log4j2
public class SoftwarePackageService {
  private static final TypeReference<List<String>> STRING_LIST_TYPE = new TypeReference<>() {
  };
  private static final TypeReference<Map<String, String>> STRING_MAP_TYPE = new TypeReference<>() {
  };

  private final SoftwarePackageRepository softwarePackageRepository;
  private final ObjectMapper objectMapper;

  @Value("${software.install.storage-path:./software-install-storage}")
  private String storagePath;

  private Path storageRoot;

  @PostConstruct
  void initStorage() throws IOException {
    storageRoot = Paths.get(storagePath).toAbsolutePath().normalize();
    Files.createDirectories(storageRoot);
    log.info("Software install storage initialized at {}", storageRoot);
  }

  @Transactional(readOnly = true)
  public List<SoftwarePackageDto> findAll() {
    return softwarePackageRepository.findAllByOrderByCreatedAtDesc().stream()
        .map(softwarePackage -> toDto(softwarePackage, false))
        .toList();
  }

  @Transactional(readOnly = true)
  public SoftwarePackageDto findById(Long id) {
    return toDto(findEntityById(id), true);
  }

  public SoftwarePackage findEntityById(Long id) {
    return softwarePackageRepository.findById(id)
        .orElseThrow(() -> new SoftwarePackageNotFoundException(id));
  }

  @Transactional
  public SoftwarePackageDto createWindowsArchive(String name, MultipartFile archive)
      throws IOException {
    if (archive == null || archive.isEmpty()) {
      throw new IllegalArgumentException("Archive is empty");
    }
    if (!StringUtils.hasText(archive.getOriginalFilename())
        || !archive.getOriginalFilename().toLowerCase().endsWith(".zip")) {
      throw new IllegalArgumentException("Only .zip archives are supported");
    }

    SoftwarePackage softwarePackage = new SoftwarePackage();
    softwarePackage.setName(name.trim());
    softwarePackage.setType(SoftwarePackageType.WINDOWS_ARCHIVE_MSI);
    softwarePackage.setCreatedAt(new Date());
    softwarePackage.setUpdatedAt(softwarePackage.getCreatedAt());
    softwarePackage = softwarePackageRepository.save(softwarePackage);

    Path packageDir = storageRoot.resolve(String.valueOf(softwarePackage.getId()));
    Files.createDirectories(packageDir);
    Path archivePath = packageDir.resolve("bundle.zip");
    try (InputStream inputStream = archive.getInputStream()) {
      Files.copy(inputStream, archivePath, StandardCopyOption.REPLACE_EXISTING);
    }

    softwarePackage.setArchiveStoragePath(storageRoot.relativize(archivePath).toString());
    softwarePackage.setArchiveOriginalFileName(archive.getOriginalFilename());
    softwarePackage.setUpdatedAt(new Date());
    softwarePackage = softwarePackageRepository.save(softwarePackage);
    log.info("Software package created: id={}, type={}, name={}, archiveFile={}, size={}",
        softwarePackage.getId(),
        softwarePackage.getType(),
        softwarePackage.getName(),
        softwarePackage.getArchiveOriginalFileName(),
        archive.getSize());
    return toDto(softwarePackage, true);
  }

  @Transactional
  public SoftwarePackageDto configureWindowsArchive(Long packageId,
      SoftwarePackageWindowsArchiveConfigDto request) {
    SoftwarePackage softwarePackage = findEntityById(packageId);
    ensureType(softwarePackage, SoftwarePackageType.WINDOWS_ARCHIVE_MSI);
    ArchiveContents contents = scanArchive(softwarePackage);

    if (!contents.msiPaths().contains(request.getSelectedMsiPath())) {
      throw new IllegalArgumentException("Selected MSI path does not exist in archive");
    }
    List<String> selectedMstPaths = normalizeList(request.getSelectedMstPaths());
    for (String mstPath : selectedMstPaths) {
      if (!contents.mstPaths().contains(mstPath)) {
        throw new IllegalArgumentException("Selected MST path does not exist in archive: " + mstPath);
      }
    }

    softwarePackage.setSelectedMsiPath(request.getSelectedMsiPath().trim());
    softwarePackage.setSelectedMstPathsJson(writeJson(selectedMstPaths));
    softwarePackage.setInstallPropertiesJson(writeJson(
        request.getInstallProperties() == null ? Collections.emptyMap() : request.getInstallProperties()));
    softwarePackage.setAdditionalArgs(StringUtils.hasText(request.getAdditionalArgs())
        ? request.getAdditionalArgs().trim()
        : null);
    softwarePackage.setUpdatedAt(new Date());
    SoftwarePackage saved = softwarePackageRepository.save(softwarePackage);
    log.info("Software package configured: id={}, type={}, selectedMsiPath={}, mstCount={}, properties={}, hasAdditionalArgs={}",
        saved.getId(),
        saved.getType(),
        saved.getSelectedMsiPath(),
        selectedMstPaths.size(),
        request.getInstallProperties() == null ? 0 : request.getInstallProperties().size(),
        StringUtils.hasText(saved.getAdditionalArgs()));
    return toDto(saved, true);
  }

  @Transactional
  public SoftwarePackageDto createWingetPackage(SoftwarePackageCreateWingetDto request) {
    SoftwarePackage softwarePackage = new SoftwarePackage();
    softwarePackage.setName(request.getName().trim());
    softwarePackage.setType(SoftwarePackageType.WINDOWS_WINGET);
    softwarePackage.setWingetPackageId(request.getPackageId().trim());
    softwarePackage.setWingetVersion(trimToNull(request.getVersion()));
    softwarePackage.setWingetSource(trimToNull(request.getSource()));
    softwarePackage.setWingetOverrideArgs(trimToNull(request.getOverrideArgs()));
    softwarePackage.setCreatedAt(new Date());
    softwarePackage.setUpdatedAt(softwarePackage.getCreatedAt());
    SoftwarePackage saved = softwarePackageRepository.save(softwarePackage);
    log.info("Software package created: id={}, type={}, name={}, packageId={}, version={}, source={}",
        saved.getId(),
        saved.getType(),
        saved.getName(),
        saved.getWingetPackageId(),
        saved.getWingetVersion(),
        saved.getWingetSource());
    return toDto(saved, true);
  }

  @Transactional
  public SoftwarePackageDto createLinuxRepositoryPackage(
      SoftwarePackageCreateLinuxRepositoryDto request) {
    List<String> debianPackages = normalizeList(request.getDebianPackages());
    List<String> archPackages = normalizeList(request.getArchPackages());
    List<String> calculatePackages = normalizeList(request.getCalculatePackages());
    if (debianPackages.isEmpty() && archPackages.isEmpty() && calculatePackages.isEmpty()) {
      throw new IllegalArgumentException("At least one Linux package list must be provided");
    }

    SoftwarePackage softwarePackage = new SoftwarePackage();
    softwarePackage.setName(request.getName().trim());
    softwarePackage.setType(SoftwarePackageType.LINUX_REPOSITORY);
    softwarePackage.setDebianPackagesJson(writeJson(debianPackages));
    softwarePackage.setArchPackagesJson(writeJson(archPackages));
    softwarePackage.setCalculatePackagesJson(writeJson(calculatePackages));
    softwarePackage.setCreatedAt(new Date());
    softwarePackage.setUpdatedAt(softwarePackage.getCreatedAt());
    SoftwarePackage saved = softwarePackageRepository.save(softwarePackage);
    log.info("Software package created: id={}, type={}, name={}, debianPackages={}, archPackages={}, calculatePackages={}",
        saved.getId(),
        saved.getType(),
        saved.getName(),
        debianPackages.size(),
        archPackages.size(),
        calculatePackages.size());
    return toDto(saved, true);
  }

  public Path resolveArchivePath(SoftwarePackage softwarePackage) {
    if (!StringUtils.hasText(softwarePackage.getArchiveStoragePath())) {
      throw new IllegalArgumentException("Software package does not have an archive");
    }
    return storageRoot.resolve(softwarePackage.getArchiveStoragePath()).normalize();
  }

  public String buildArchiveDownloadUrl(Long packageId, String serverUrl) {
    if (!StringUtils.hasText(serverUrl)) {
      throw new IllegalArgumentException("serverUrl is required for archive install jobs");
    }
    String normalized = serverUrl.trim();
    while (normalized.endsWith("/")) {
      normalized = normalized.substring(0, normalized.length() - 1);
    }
    return normalized + "/software-packages/" + packageId + "/archive";
  }

  public SoftwarePackageDto toDto(SoftwarePackage softwarePackage) {
    return toDto(softwarePackage, true);
  }

  private SoftwarePackageDto toDto(SoftwarePackage softwarePackage, boolean includeArchiveContents) {
    ArchiveContents contents = includeArchiveContents
        && softwarePackage.getType() == SoftwarePackageType.WINDOWS_ARCHIVE_MSI
            ? scanArchive(softwarePackage)
            : ArchiveContents.EMPTY;
    List<String> selectedMstPaths = readStringList(softwarePackage.getSelectedMstPathsJson());
    Map<String, String> installProperties = readStringMap(softwarePackage.getInstallPropertiesJson());
    List<String> debianPackages = readStringList(softwarePackage.getDebianPackagesJson());
    List<String> archPackages = readStringList(softwarePackage.getArchPackagesJson());
    List<String> calculatePackages = readStringList(softwarePackage.getCalculatePackagesJson());
    boolean configured = switch (softwarePackage.getType()) {
    case WINDOWS_ARCHIVE_MSI -> StringUtils.hasText(softwarePackage.getSelectedMsiPath());
    case WINDOWS_WINGET -> StringUtils.hasText(softwarePackage.getWingetPackageId());
    case LINUX_REPOSITORY -> !debianPackages.isEmpty() || !archPackages.isEmpty()
        || !calculatePackages.isEmpty();
    };
    return new SoftwarePackageDto(
        softwarePackage.getId(),
        softwarePackage.getName(),
        softwarePackage.getType(),
        softwarePackage.getArchiveOriginalFileName(),
        configured,
        softwarePackage.getSelectedMsiPath(),
        selectedMstPaths,
        contents.msiPaths(),
        contents.mstPaths(),
        installProperties,
        softwarePackage.getAdditionalArgs(),
        softwarePackage.getWingetPackageId(),
        softwarePackage.getWingetVersion(),
        softwarePackage.getWingetSource(),
        softwarePackage.getWingetOverrideArgs(),
        debianPackages,
        archPackages,
        calculatePackages,
        softwarePackage.getCreatedAt(),
        softwarePackage.getUpdatedAt());
  }

  private void ensureType(SoftwarePackage softwarePackage, SoftwarePackageType expectedType) {
    if (softwarePackage.getType() != expectedType) {
      throw new IllegalArgumentException(
          "Software package " + softwarePackage.getId() + " has type " + softwarePackage.getType()
              + ", expected " + expectedType);
    }
  }

  private ArchiveContents scanArchive(SoftwarePackage softwarePackage) {
    if (!StringUtils.hasText(softwarePackage.getArchiveStoragePath())) {
      return ArchiveContents.EMPTY;
    }
    Path archivePath = resolveArchivePath(softwarePackage);
    if (!Files.isRegularFile(archivePath)) {
      return ArchiveContents.EMPTY;
    }
    List<String> msiPaths = new java.util.ArrayList<>();
    List<String> mstPaths = new java.util.ArrayList<>();
    try (InputStream inputStream = Files.newInputStream(archivePath);
        ZipInputStream zipInputStream = new ZipInputStream(inputStream)) {
      ZipEntry entry;
      while ((entry = zipInputStream.getNextEntry()) != null) {
        if (entry.isDirectory()) {
          continue;
        }
        String name = entry.getName();
        String lower = name.toLowerCase();
        if (lower.endsWith(".msi")) {
          msiPaths.add(name);
        } else if (lower.endsWith(".mst")) {
          mstPaths.add(name);
        }
      }
    } catch (IOException e) {
      throw new IllegalStateException("Failed to read software package archive", e);
    }
    return new ArchiveContents(List.copyOf(msiPaths), List.copyOf(mstPaths));
  }

  private String trimToNull(String value) {
    return StringUtils.hasText(value) ? value.trim() : null;
  }

  private List<String> normalizeList(List<String> input) {
    if (input == null || input.isEmpty()) {
      return Collections.emptyList();
    }
    return input.stream()
        .filter(StringUtils::hasText)
        .map(String::trim)
        .distinct()
        .toList();
  }

  private String writeJson(Object value) {
    try {
      return objectMapper.writeValueAsString(value);
    } catch (Exception e) {
      throw new IllegalStateException("Failed to serialize software package configuration", e);
    }
  }

  private List<String> readStringList(String json) {
    if (!StringUtils.hasText(json)) {
      return Collections.emptyList();
    }
    try {
      return objectMapper.readValue(json, STRING_LIST_TYPE);
    } catch (Exception e) {
      throw new IllegalStateException("Failed to deserialize string list", e);
    }
  }

  private Map<String, String> readStringMap(String json) {
    if (!StringUtils.hasText(json)) {
      return Collections.emptyMap();
    }
    try {
      return objectMapper.readValue(json, STRING_MAP_TYPE);
    } catch (Exception e) {
      throw new IllegalStateException("Failed to deserialize string map", e);
    }
  }

  private record ArchiveContents(List<String> msiPaths, List<String> mstPaths) {
    private static final ArchiveContents EMPTY = new ArchiveContents(
        Collections.emptyList(), Collections.emptyList());
  }
}
