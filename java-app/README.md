# Java Swing Application

Desktop GUI that communicates with the Arduino Uno over USB Serial (9600 baud, 8N1) using **jSerialComm**.

## Architecture (`src/`)
- `SerialManager.java` — Manages opening/closing the serial port, background reading thread, and safe disconnect/error callbacks.
- `AppController.java` — Parses incoming protocol messages (`POT:`, `ACK:`, `STATUS:`, `ERR:`), clamps/validates outgoing commands, and marshals updates onto the Swing Event Dispatch Thread.
- `MainFrame.java` — Swing user interface (COM port selector, live potentiometer bar, quick controls, manual RGB sliders with color preview, and serial monitor log).

## Prerequisite
Download `jSerialComm-2.11.4.jar` from https://github.com/Fazecast/jSerialComm/releases and place it inside `java-app/lib/`.

## Compile & Run
Run these commands from inside the `java-app/` folder:

### Windows (CMD / PowerShell)
```bat
mkdir out
javac -cp "lib\jSerialComm-2.11.4.jar" -d out src\*.java
java -cp "out;lib\jSerialComm-2.11.4.jar" MainFrame
```

### macOS / Linux
```bash
mkdir -p out
javac -cp "lib/jSerialComm-2.11.4.jar" -d out src/*.java
java -cp "out:lib/jSerialComm-2.11.4.jar" MainFrame
```

## Troubleshooting
- **Port busy / failed to open:** Close the Arduino IDE Serial Monitor before clicking **Connect**.
- **No response immediately after connecting:** Arduino Uno resets automatically when the serial port opens (~2 seconds). Wait for `RX <- STATUS:READY`.
