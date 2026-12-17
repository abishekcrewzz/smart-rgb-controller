// Smart RGB LED Controller
// Course Paper: Java Swing GUI <-> Arduino Uno (USB Serial, 9600 baud)
// Hardware (5-101 Robotika Lab Inventory):
//   - KS0001 UNO R3 Board (Arduino Uno)
//   - KS0014 Potentiometer Module (Analog Rotation Sensor -> A0)
//   - KS0459 10mm Highlight Full-color LED RGB Module (Common Anode -> D11/D9/D10)

const bool COMMON_ANODE = true; // KS0459 & Wokwi default RGB LED are common anode

const int POT_PIN   = A0;
const int RED_PIN   = 11; // PWM ~
const int GREEN_PIN = 9;  // PWM ~
const int BLUE_PIN  = 10; // PWM ~

const unsigned long TELEMETRY_INTERVAL_MS = 200;

bool ledOn = true;
bool autoMode = true; // true = potentiometer drives color, false = Java RGB sliders drive color

int manualR = 255;
int manualG = 120;
int manualB = 0;

int lastPotSent = -1;
unsigned long lastTelemetryMs = 0;

String rxBuffer = "";

void applyPwm(int pin, int value) {
  int clamped = constrain(value, 0, 255);
  int pwm = COMMON_ANODE ? (255 - clamped) : clamped;
  analogWrite(pin, pwm);
}

void setRgb(int r, int g, int b) {
  applyPwm(RED_PIN, r);
  applyPwm(GREEN_PIN, g);
  applyPwm(BLUE_PIN, b);
}

void updateAutoColor(int potValue) {
  int r = 0;
  int g = 0;
  int b = 0;

  if (potValue <= 341) {
    int t = map(potValue, 0, 341, 0, 255);
    r = 255 - t;
    g = t;
    b = 0;
  } else if (potValue <= 682) {
    int t = map(potValue, 342, 682, 0, 255);
    r = 0;
    g = 255 - t;
    b = t;
  } else {
    int t = map(potValue, 683, 1023, 0, 255);
    r = t;
    g = 0;
    b = 255 - t;
  }

  setRgb(r, g, b);
}

void refreshLedOutput(int potValue) {
  if (!ledOn) {
    setRgb(0, 0, 0);
  } else if (autoMode) {
    updateAutoColor(potValue);
  } else {
    setRgb(manualR, manualG, manualB);
  }
}

bool parseByteStrict(String text, int &outValue) {
  text.trim();
  if (text.length() == 0 || text.length() > 3) {
    return false;
  }
  for (unsigned int i = 0; i < text.length(); i++) {
    if (!isDigit(text.charAt(i))) {
      return false;
    }
  }
  int val = text.toInt();
  if (val < 0 || val > 255) {
    return false;
  }
  outValue = val;
  return true;
}

void handleCommand(String cmd) {
  cmd.trim();
  if (cmd.length() == 0) {
    return;
  }

  if (cmd.equals("LED:ON")) {
    ledOn = true;
    Serial.println("ACK:LED_ON");
  } else if (cmd.equals("LED:OFF")) {
    ledOn = false;
    Serial.println("ACK:LED_OFF");
  } else if (cmd.equals("MODE:AUTO")) {
    autoMode = true;
    Serial.println("ACK:MODE_AUTO");
  } else if (cmd.equals("MODE:MANUAL")) {
    autoMode = false;
    Serial.println("ACK:MODE_MANUAL");
  } else if (cmd.startsWith("RGB:")) {
    String values = cmd.substring(4);
    int c1 = values.indexOf(',');
    int c2 = values.indexOf(',', c1 + 1);
    int c3 = values.indexOf(',', c2 + 1);
    if (c1 < 0 || c2 < 0 || c3 >= 0) {
      Serial.println("ERR:BAD_RGB");
      return;
    }

    int r = 0;
    int g = 0;
    int b = 0;
    if (!parseByteStrict(values.substring(0, c1), r) ||
        !parseByteStrict(values.substring(c1 + 1, c2), g) ||
        !parseByteStrict(values.substring(c2 + 1), b)) {
      Serial.println("ERR:BAD_RGB");
      return;
    }

    manualR = r;
    manualG = g;
    manualB = b;
    autoMode = false;
    ledOn = true;

    Serial.print("ACK:RGB:");
    Serial.print(manualR);
    Serial.print(",");
    Serial.print(manualG);
    Serial.print(",");
    Serial.println(manualB);
  } else if (cmd.equals("STATUS?")) {
    Serial.print("STATUS:");
    Serial.print(ledOn ? "ON" : "OFF");
    Serial.print(",");
    Serial.println(autoMode ? "AUTO" : "MANUAL");
  } else {
    Serial.println("ERR:BAD_CMD");
  }
}

void readSerialCommands() {
  while (Serial.available() > 0) {
    char ch = (char)Serial.read();
    if (ch == '\r') {
      continue;
    }
    if (ch == '\n') {
      handleCommand(rxBuffer);
      rxBuffer = "";
    } else if (rxBuffer.length() < 64) {
      rxBuffer += ch;
    } else {
      // Discard overly long malformed lines cleanly
      rxBuffer = "";
      Serial.println("ERR:LINE_TOO_LONG");
    }
  }
}

void setup() {
  pinMode(RED_PIN, OUTPUT);
  pinMode(GREEN_PIN, OUTPUT);
  pinMode(BLUE_PIN, OUTPUT);
  setRgb(0, 0, 0);

  Serial.begin(9600);
  Serial.println("STATUS:READY");
}

void loop() {
  readSerialCommands();

  int potValue = analogRead(POT_PIN);
  refreshLedOutput(potValue);

  unsigned long now = millis();
  if (now - lastTelemetryMs >= TELEMETRY_INTERVAL_MS) {
    lastTelemetryMs = now;
    if (abs(potValue - lastPotSent) >= 3 || lastPotSent == -1) {
      Serial.print("POT:");
      Serial.println(potValue);
      lastPotSent = potValue;
    }
  }
}
