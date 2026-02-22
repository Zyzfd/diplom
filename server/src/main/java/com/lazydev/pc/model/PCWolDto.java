package com.lazydev.pc.model;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

public class PCWolDto {
  @Size(min = 1, max = 64)
  @Pattern(regexp = "^((25[0-5]|2[0-4]\\d|1?\\d?\\d)(\\.|$)){4}$",
      message = "broadcastIp must be a valid IPv4 address")
  @Getter
  @Setter
  private String broadcastIp;

  @Getter
  @Setter
  private Integer wolPort;
}
