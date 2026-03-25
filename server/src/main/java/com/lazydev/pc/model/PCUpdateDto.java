package com.lazydev.pc.model;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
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

  private Long pcGroupId;

  @Size(max = 64)
  private String pcGroupName;

  @AssertTrue(message = "Either pcGroupId or pcGroupName must be provided")
  public boolean isPcGroupPresent() {
    return pcGroupId != null || (pcGroupName != null && !pcGroupName.trim().isEmpty());
  }
}
