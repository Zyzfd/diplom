package com.lazydev.softwareinstall.model;

import java.util.Date;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SoftwarePackageDto {
  private Long id;
  private String name;
  private SoftwarePackageType type;
  private String archiveOriginalFileName;
  private Boolean configured;
  private String selectedMsiPath;
  private List<String> selectedMstPaths;
  private List<String> availableMsiPaths;
  private List<String> availableMstPaths;
  private Map<String, String> installProperties;
  private String additionalArgs;
  private String wingetPackageId;
  private String wingetVersion;
  private String wingetSource;
  private String wingetOverrideArgs;
  private List<String> debianPackages;
  private List<String> archPackages;
  private List<String> calculatePackages;
  private Date createdAt;
  private Date updatedAt;
}
