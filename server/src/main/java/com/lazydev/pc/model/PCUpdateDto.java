package com.lazydev.pc.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class PCUpdateDto {
  @NotBlank
  @Size(min = 1, max = 64)
  private String name;

  @NotNull
  private Long pcGroupId;
}
