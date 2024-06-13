package com.lazydev.os;

import com.lazydev.os.classes.CalculateLinux;
import com.lazydev.os.classes.DebianLinux;

public class OSFactory {

  public OS getOS(String type) {
    OS toReturn = null;
    if (type.contains("debian")) {
      toReturn = new DebianLinux();
    } else if (type.contains("calculate")) {
      toReturn = new CalculateLinux();
    } else {
      throw new IllegalArgumentException("Wrong OS type:" + type);
    }
    return toReturn;
  }
}
