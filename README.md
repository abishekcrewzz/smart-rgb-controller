# Smart RGB LED Controller

A Java Swing desktop GUI communicating with an Arduino Uno over USB Serial (9600 baud) to read live potentiometer telemetry and control a full-color RGB LED.

**Author:** `<Abishek Parakkal>`  
**Course:** Course projects 2: Java  
**Date:** December 2026

## Overview
The system supports two operating modes:
- **AUTO:** Turning the physical potentiometer sweeps the RGB LED smoothly across the color spectrum while streaming live readings (`0–1023`) to the desktop GUI.
- **MANUAL:** RGB sliders and `LED ON` / `LED OFF` buttons in the Java Swing app set the LED color directly and receive explicit `ACK:` confirmations from the Arduino.

## Components (5-101 Robotika Lab Inventory)
- **KS0001 UNO R3 BOARD** (Arduino Uno)
- **KS0014 Potentiometer Module** (Analog Rotation Sensor, connected to `A0`)
- **KS0459 10mm Full-color LED RGB Module** (Common Anode, connected to PWM pins `D11`, `D9`, `D10`)
- Breadboard, jumper wires, USB data cable (plus 3 x 220 Ω resistors in the Wokwi simulation)

## Repository Structure
- `arduino/smart_rgb_controller.ino` — Non-blocking Arduino sketch (`millis()` scheduling, no `delay()` in `loop()`)
- `arduino/diagram.json` — Wokwi simulation circuit definition
- `java-app/src/` — Java Swing GUI (`MainFrame.java`), protocol logic (`AppController.java`), and serial layer (`SerialManager.java`)
- `java-app/lib/` — Place `jSerialComm-2.11.4.jar` here
- `java-app/README.md` — Build and troubleshooting instructions for the Java app
- `docs/index.html` — GitHub Pages technical report (all 9 required sections)
- `docs/screenshots/` — GUI screenshot (`gui.png`)
- `assets/` — Wiring diagram (`wiring-diagram.png`) and hardware setup photo (`demo-photo.jpg`)

## How to Run

### 1. Upload the Arduino Sketch
1. Open `arduino/smart_rgb_controller.ino` in the **Arduino IDE**.
2. Select **Tools → Board → Arduino Uno** and the matching **Port**.
3. Click **Upload** and wait for `Done uploading`.
4. **Close the Arduino Serial Monitor** before connecting from Java.

### 2. Run the Java Swing App
Place `jSerialComm-2.11.4.jar` in `java-app/lib/`, then run from inside `java-app/`:

```bash
# macOS / Linux
mkdir -p out
javac -cp "lib/jSerialComm-2.11.4.jar" -d out src/*.java
java -cp "out:lib/jSerialComm-2.11.4.jar" MainFrame
```

```bat
:: Windows
mkdir out
javac -cp "lib\jSerialComm-2.11.4.jar" -d out src\*.java
java -cp "out;lib\jSerialComm-2.11.4.jar" MainFrame
```

Select your Arduino COM port, click **Connect**, and wait ~2 seconds for `STATUS:READY`.

## Serial Protocol Summary (9600 baud, 8N1, newline-terminated)

### Arduino → Java
| Message | Meaning |
| :--- | :--- |
| `STATUS:READY` | Sent once on board startup |
| `POT:<0-1023>` | Live analog reading from potentiometer (`A0`) |
| `STATUS:<ON|OFF>,<AUTO|MANUAL>` | Current LED power and mode state |
| `ACK:<ACTION>` | Command confirmation (e.g., `ACK:LED_ON`, `ACK:RGB:255,120,0`) |
| `ERR:<REASON>` | Validation/format error (`ERR:BAD_CMD`, `ERR:BAD_RGB`, `ERR:LINE_TOO_LONG`) |

### Java → Arduino
| Command | Action |
| :--- | :--- |
| `LED:ON` / `LED:OFF` | Turn RGB LED output on or off |
| `MODE:AUTO` | Potentiometer drives RGB color sweep |
| `MODE:MANUAL` | Java RGB sliders drive LED color |
| `RGB:<r>,<g>,<b>` | Set manual RGB color (`0–255` each) and turn LED on |
| `STATUS?` | Request current `STATUS:` state |

## Screenshots & Hardware Photo
*(Replace placeholders with your real screenshots before final submission.)*
- Java Swing GUI: `docs/screenshots/gui.png`
- Wokwi Wiring Diagram: `assets/wiring-diagram.png`
- Physical Hardware Setup: `assets/demo-photo.jpg`

## Known Limitations
- Arduino Uno automatically resets when opening a USB Serial port (~2-second pause before receiving commands).
- Manual port selection is required when multiple USB serial devices are connected.

## Documentation & Simulation Links
- **GitHub Pages Report:** `<PASTE_YOUR_GITHUB_PAGES_URL>`
- **Wokwi Prototype:** `<https://wokwi.com/projects/483660240240314369>`
- **Optional Demo Video:** `<PASTE_VIDEO_URL_OR_REMOVE>`