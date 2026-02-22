package com.lazydev.pc.repository;

public class PCGroupNotFoundException extends RuntimeException {
  public PCGroupNotFoundException(Long id) {
    super(String.format("PC group with id [%s] is not found", id));
  }
}
