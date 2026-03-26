package com.lazydev.softwareinstall.controller;

import com.lazydev.softwareinstall.model.SoftwarePackageCreateLinuxRepositoryDto;
import com.lazydev.softwareinstall.model.SoftwarePackageCreateWingetDto;
import com.lazydev.softwareinstall.model.SoftwarePackageDto;
import com.lazydev.softwareinstall.model.SoftwarePackageWindowsArchiveConfigDto;
import com.lazydev.softwareinstall.service.SoftwarePackageService;
import jakarta.validation.Valid;
import java.io.IOException;
import java.nio.file.Files;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/software-packages")
@RequiredArgsConstructor
@Log4j2
public class SoftwarePackageController {
  private final SoftwarePackageService softwarePackageService;

  @GetMapping
  public java.util.List<SoftwarePackageDto> findAll() {
    return softwarePackageService.findAll();
  }

  @GetMapping("/{packageId}")
  public SoftwarePackageDto findById(@PathVariable Long packageId) {
    return softwarePackageService.findById(packageId);
  }

  @PostMapping(value = "/windows/archive", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public SoftwarePackageDto createWindowsArchive(
      @RequestParam String name,
      @RequestPart MultipartFile archive) throws IOException {
    log.debug("Upload Windows archive package {}", name);
    return softwarePackageService.createWindowsArchive(name, archive);
  }

  @PutMapping("/{packageId}/windows/archive-config")
  public SoftwarePackageDto configureWindowsArchive(@PathVariable Long packageId,
      @Valid @RequestBody SoftwarePackageWindowsArchiveConfigDto request) {
    log.debug("Configure Windows archive package {}", packageId);
    return softwarePackageService.configureWindowsArchive(packageId, request);
  }

  @PostMapping("/windows/winget")
  public SoftwarePackageDto createWingetPackage(
      @Valid @RequestBody SoftwarePackageCreateWingetDto request) {
    log.debug("Create winget software package {}", request.getName());
    return softwarePackageService.createWingetPackage(request);
  }

  @PostMapping("/linux/repository")
  public SoftwarePackageDto createLinuxRepositoryPackage(
      @Valid @RequestBody SoftwarePackageCreateLinuxRepositoryDto request) {
    log.debug("Create linux repository software package {}", request.getName());
    return softwarePackageService.createLinuxRepositoryPackage(request);
  }

  @GetMapping("/{packageId}/archive")
  public ResponseEntity<Resource> downloadArchive(@PathVariable Long packageId) throws IOException {
    var softwarePackage = softwarePackageService.findEntityById(packageId);
    var archivePath = softwarePackageService.resolveArchivePath(softwarePackage);
    if (!Files.isRegularFile(archivePath)) {
      throw new IllegalArgumentException("Archive file not found for software package " + packageId);
    }
    Resource resource = new FileSystemResource(archivePath);
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION,
            "attachment; filename=\"" + resource.getFilename() + "\"")
        .contentType(MediaType.APPLICATION_OCTET_STREAM)
        .contentLength(Files.size(archivePath))
        .body(resource);
  }
}
