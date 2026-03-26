package com.lazydev.pc.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PCClientUpdateStatusDto {
  private Long pcId;
  private String currentVersion;
  private String latestVersion;
  private Boolean updateAvailable;
  private String downloadUrl;
  private String message;
}
