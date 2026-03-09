package com.lazydev.remotedesktop.service;

public class RemoteDesktopException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  public RemoteDesktopException(String message) {
    super(message);
  }

  public RemoteDesktopException(String message, Throwable cause) {
    super(message, cause);
  }
}
