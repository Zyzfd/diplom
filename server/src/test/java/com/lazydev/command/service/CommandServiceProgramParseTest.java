package com.lazydev.command.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lazydev.program.model.ProgramUpsertDto;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class CommandServiceProgramParseTest {

  private final CommandService commandService = new CommandService(null, null, null,
      new ObjectMapper());

  @Test
  void parseProgramsJsonHandlesQuotedJsonArrayFromWindowsClient() {
    String payload =
        "\"[{\\\"name\\\":\\\"7-Zip\\\",\\\"version\\\":\\\"24.09\\\",\\\"installSource\\\":\\\"winget\\\"}]\"";

    @SuppressWarnings("unchecked")
    List<ProgramUpsertDto> programs = (List<ProgramUpsertDto>) ReflectionTestUtils.invokeMethod(
        commandService, "parseProgramsJson", payload);

    assertThat(programs)
        .hasSize(1)
        .extracting(ProgramUpsertDto::getName, ProgramUpsertDto::getVersion,
            ProgramUpsertDto::getInstallSource)
        .containsExactly(org.assertj.core.groups.Tuple.tuple("7-Zip", "24.09", "winget"));
  }

  @Test
  void parseProgramsJsonHandlesNoiseAroundJsonArray() {
    String payload = "winget output header\r\n"
        + "[{\"name\":\"Google Chrome\",\"version\":\"134.0.0.0\",\"installSource\":\"manual\"}]\r\n"
        + "footer";

    @SuppressWarnings("unchecked")
    List<ProgramUpsertDto> programs = (List<ProgramUpsertDto>) ReflectionTestUtils.invokeMethod(
        commandService, "parseProgramsJson", payload);

    assertThat(programs)
        .hasSize(1)
        .extracting(ProgramUpsertDto::getName, ProgramUpsertDto::getVersion,
            ProgramUpsertDto::getInstallSource)
        .containsExactly(
            org.assertj.core.groups.Tuple.tuple("Google Chrome", "134.0.0.0", "manual"));
  }

  @Test
  void parseProgramsJsonDoesNotRecurseForeverOnInvalidBracketWrappedPayload() {
    String payload = "[Select-Object is not recognized]";

    assertThatThrownBy(
        () -> ReflectionTestUtils.invokeMethod(commandService, "parseProgramsJson", payload))
        .isNotInstanceOf(StackOverflowError.class)
        .hasStackTraceContaining("Unrecognized token 'Select'");
  }
}
