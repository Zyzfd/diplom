package com.lazydev.os;

import static org.assertj.core.api.Assertions.assertThat;

import com.lazydev.os.classes.Windows;
import org.junit.jupiter.api.Test;

class WindowsOsTest {

  @Test
  void updateCommandUsesWindowsUpdateApiInsteadOfWinget() {
    Windows windows = new Windows();

    String command = windows.updateCommand();

    assertThat(command)
        .contains("powershell.exe")
        .contains("Microsoft.Update.Session")
        .contains("CreateUpdateSearcher")
        .contains("Install()")
        .doesNotContain("winget upgrade");
  }
}
