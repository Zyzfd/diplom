package com.lazydev.command.model;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
public class PCCustomCommandBatchDto {
  @Getter
  private String command;
  @Getter
  private List<Long> pcIds;
  @Getter
  private Long userId;
}
