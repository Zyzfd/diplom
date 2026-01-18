package com.lazydev.command.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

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
