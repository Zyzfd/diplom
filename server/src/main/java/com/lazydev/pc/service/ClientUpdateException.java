package com.lazydev.pc.service;

public class ClientUpdateException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  public ClientUpdateException(String message) {
    super(message);
  }

  public ClientUpdateException(String message, Throwable cause) {
    super(message, cause);
  }
}
