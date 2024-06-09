package com.lazydev.pc.repository;

public class PCNotFoundException extends RuntimeException {
  public PCNotFoundException(Long id) {
    super(String.format("PC with id [%s] is not found", id));
  }
}
