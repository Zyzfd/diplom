package com.lazydev.provisioning.model;

import java.util.Date;
import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
public class ProvisioningCredentialDto {
  @Getter
  private Long id;

  @Getter
  private String name;

  @Getter
  private String username;

  @Getter
  private ProvisioningCredentialAuthType authType;

  @Getter
  private Boolean enabled;

  @Getter
  private Date createdAt;

  @Getter
  private Date updatedAt;
}
