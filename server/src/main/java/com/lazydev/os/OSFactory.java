package com.lazydev.os;

import com.lazydev.os.classes.CalculateLinux;
import com.lazydev.os.classes.DebianLinux;

public class OSFactory {

  public OS getOS(String type) {
    OS toReturn = null;
    switch (type) {
      case "Debian":
        toReturn = new DebianLinux();
        break;
      case "Calculate":
        toReturn = new CalculateLinux();
        break;
      default:
        throw new IllegalArgumentException("Wrong OS type:" + type);
    }
    return toReturn;
  }
}
