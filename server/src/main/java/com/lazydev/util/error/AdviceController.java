package com.lazydev.util.error;

import com.lazydev.pc.repository.MacNotFoundException;
import com.lazydev.pc.repository.PCGroupNotFoundException;
import com.lazydev.pc.repository.PCNotFoundException;
import com.lazydev.pc.service.ClientUpdateException;
import com.lazydev.remotedesktop.service.RemoteDesktopException;
import com.lazydev.softwareinstall.service.SoftwareInstallException;
import com.lazydev.softwareinstall.service.SoftwareInstallJobNotFoundException;
import com.lazydev.softwareinstall.service.SoftwarePackageNotFoundException;
import com.lazydev.provisioning.repository.EnrollmentTokenInvalidException;
import com.lazydev.provisioning.repository.ProvisioningCredentialNotFoundException;
import com.lazydev.provisioning.repository.ProvisioningJobNotFoundException;
import com.lazydev.program.repository.ProgramNotFoundException;
import com.lazydev.user.repository.LoginNotFoundException;
import com.lazydev.user.repository.LoginPasswordFailedException;
import com.lazydev.provisioning.service.ProvisioningException;
import com.lazydev.util.validation.ValidationException;
import java.util.stream.Collectors;
import lombok.extern.log4j.Log4j2;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;

@ControllerAdvice(annotations = RestController.class)
@Log4j2
public class AdviceController {
  @ExceptionHandler({ ValidationException.class, PCNotFoundException.class,
      PCGroupNotFoundException.class, MacNotFoundException.class, LoginNotFoundException.class,
      LoginPasswordFailedException.class, ProgramNotFoundException.class,
      EnrollmentTokenInvalidException.class,
      ProvisioningCredentialNotFoundException.class,
      ProvisioningJobNotFoundException.class,
      ProvisioningException.class,
      ClientUpdateException.class,
      SoftwareInstallException.class,
      SoftwareInstallJobNotFoundException.class,
      SoftwarePackageNotFoundException.class,
      RemoteDesktopException.class })
  public ResponseEntity<Object> handleException(Throwable e) {
    return new ResponseEntity<>(e.getMessage(), HttpStatus.BAD_REQUEST);
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<Object> handleBindException(
      MethodArgumentNotValidException e) {
    final ValidationException validationException = new ValidationException(
        e.getBindingResult().getAllErrors().stream()
            .map(DefaultMessageSourceResolvable::getDefaultMessage)
            .collect(Collectors.toSet()));
    return handleException(validationException);
  }

  @ExceptionHandler(MaxUploadSizeExceededException.class)
  public ResponseEntity<Object> handleMaxUploadSizeExceededException(
      MaxUploadSizeExceededException e) {
    return new ResponseEntity<>(
        "Uploaded archive exceeds the configured server upload limit. "
            + "Increase spring.servlet.multipart.max-file-size / max-request-size if needed.",
        HttpStatus.PAYLOAD_TOO_LARGE);
  }

  @ExceptionHandler(AsyncRequestNotUsableException.class)
  public void handleAsyncRequestNotUsableException(AsyncRequestNotUsableException e) {
    log.warn("Client disconnected before REST response completed: {}", e.getMessage());
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<Object> handleUnknownException(Throwable e) {
    log.error("Unhandled REST exception", e);
    return new ResponseEntity<>("Internal server error",
        HttpStatus.INTERNAL_SERVER_ERROR);
  }
}
