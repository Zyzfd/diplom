package com.lazydev.pc.repository;

public class MacNotFoundException extends RuntimeException {
  public MacNotFoundException(String mac) {
    super(String.format("PC with mac [%s] is not found", mac));
  }
}
