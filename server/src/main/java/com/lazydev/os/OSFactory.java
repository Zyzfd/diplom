package com.lazydev.os;

import com.lazydev.os.classes.ArchLinux;
import com.lazydev.os.classes.CalculateLinux;
import com.lazydev.os.classes.DebianLinux;
import com.lazydev.os.classes.Windows;

public class OSFactory {

  public OS getOS(String type) {
    OS toReturn = null;
    if (type.contains("debian")) {
      toReturn = new DebianLinux();
    } else if (type.contains("calculate")) {
      toReturn = new CalculateLinux();
    } else if (type.contains("arch")) {
      toReturn = new ArchLinux();
    } else if (type.contains("windows")) {
      toReturn = new Windows();
    } else {
      throw new IllegalArgumentException("Wrong OS type:" + type);
    }
    return toReturn;
  }
}
