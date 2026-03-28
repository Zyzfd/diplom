package com.lazydev.softwareinstall.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lazydev.softwareinstall.model.SoftwarePackage;
import com.lazydev.softwareinstall.model.SoftwarePackageCreateLinuxRepositoryDto;
import com.lazydev.softwareinstall.model.SoftwarePackageDto;
import com.lazydev.softwareinstall.repository.SoftwarePackageRepository;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

class SoftwarePackageServiceTest {

  @TempDir
  Path tempDir;

  @Test
  void createWindowsArchiveIndexesMsiAndMstFiles() throws Exception {
    SoftwarePackageRepository repository = stubRepository();

    SoftwarePackageService service = new SoftwarePackageService(repository, new ObjectMapper());
    ReflectionTestUtils.setField(service, "storagePath", tempDir.toString());
    service.initStorage();

    MockMultipartFile archive = new MockMultipartFile(
        "archive",
        "1c-client.zip",
        "application/zip",
        buildArchive());

    SoftwarePackageDto dto = service.createWindowsArchive("1C Client", archive);

    assertThat(dto.getType()).isEqualTo(com.lazydev.softwareinstall.model.SoftwarePackageType.WINDOWS_ARCHIVE_MSI);
    assertThat(dto.getAvailableMsiPaths()).containsExactly("setup/client.msi");
    assertThat(dto.getAvailableMstPaths()).containsExactly("transforms/base.mst");
    assertThat(tempDir.resolve("1").resolve("bundle.zip")).exists();
  }

  @Test
  void createLinuxRepositoryPackageRejectsEmptyPackageLists() {
    SoftwarePackageRepository repository = stubRepository();
    SoftwarePackageService service = new SoftwarePackageService(repository, new ObjectMapper());
    SoftwarePackageCreateLinuxRepositoryDto dto = new SoftwarePackageCreateLinuxRepositoryDto();
    dto.setName("Linux tools");
    dto.setDebianPackages(List.of());
    dto.setArchPackages(List.of());
    dto.setCalculatePackages(List.of());

    assertThatThrownBy(() -> service.createLinuxRepositoryPackage(dto))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("At least one Linux package list");
  }

  @Test
  void findAllReturnsLightweightArchiveSummaryWithoutScanningContents() throws Exception {
    SoftwarePackageRepository repository = stubRepository();
    SoftwarePackageService service = new SoftwarePackageService(repository, new ObjectMapper());
    ReflectionTestUtils.setField(service, "storagePath", tempDir.toString());
    service.initStorage();

    MockMultipartFile archive = new MockMultipartFile(
        "archive",
        "1c-client.zip",
        "application/zip",
        buildArchive());

    service.createWindowsArchive("1C Client", archive);

    List<SoftwarePackageDto> packages = service.findAll();

    assertThat(packages).hasSize(1);
    assertThat(packages.getFirst().getAvailableMsiPaths()).isEmpty();
    assertThat(packages.getFirst().getAvailableMstPaths()).isEmpty();
    assertThat(packages.getFirst().getArchiveOriginalFileName()).isEqualTo("1c-client.zip");
  }

  private byte[] buildArchive() throws Exception {
    ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
    try (ZipOutputStream zip = new ZipOutputStream(outputStream, StandardCharsets.UTF_8)) {
      zip.putNextEntry(new ZipEntry("setup/client.msi"));
      zip.write("msi".getBytes(StandardCharsets.UTF_8));
      zip.closeEntry();

      zip.putNextEntry(new ZipEntry("transforms/base.mst"));
      zip.write("mst".getBytes(StandardCharsets.UTF_8));
      zip.closeEntry();

      zip.putNextEntry(new ZipEntry("files/readme.txt"));
      zip.write("extra".getBytes(StandardCharsets.UTF_8));
      zip.closeEntry();
    }
    return outputStream.toByteArray();
  }

  private SoftwarePackageRepository stubRepository() {
    AtomicLong ids = new AtomicLong(1L);
    List<SoftwarePackage> stored = new ArrayList<>();
    return (SoftwarePackageRepository) Proxy.newProxyInstance(
        SoftwarePackageRepository.class.getClassLoader(),
        new Class[] {SoftwarePackageRepository.class},
        (proxy, method, args) -> {
          return switch (method.getName()) {
          case "save" -> {
            SoftwarePackage softwarePackage = (SoftwarePackage) args[0];
            if (softwarePackage.getId() == null) {
              softwarePackage.setId(ids.getAndIncrement());
            }
            stored.removeIf(item -> item.getId().equals(softwarePackage.getId()));
            stored.add(softwarePackage);
            yield softwarePackage;
          }
          case "findById" -> stored.stream()
              .filter(item -> item.getId().equals(args[0]))
              .findFirst();
          case "findAllByOrderByCreatedAtDesc" -> List.copyOf(stored);
          case "toString" -> "SoftwarePackageRepositoryStub";
          case "hashCode" -> System.identityHashCode(proxy);
          case "equals" -> proxy == args[0];
          default -> throw new UnsupportedOperationException("Unexpected repository method: " + method.getName());
          };
        });
  }
}
