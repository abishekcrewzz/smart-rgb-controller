import com.fazecast.jSerialComm.SerialPort;
import javax.swing.SwingUtilities;

public class AppController {
    public interface ViewListener {
        void onConnectionChanged(boolean connected, String message);
        void onPotentiometerUpdated(int value);
        void onStateUpdated(String statusText);
        void onLogMessage(String line);
    }

    private final SerialManager serial = new SerialManager();
    private final ViewListener view;

    public AppController(ViewListener view) {
        this.view = view;
    }

    public SerialPort[] getPorts() {
        return serial.listAvailablePorts();
    }

    public void connect(String portName) {
        if (portName == null || portName.trim().isEmpty()) {
            SwingUtilities.invokeLater(() -> view.onConnectionChanged(false, "No COM port selected."));
            return;
        }

        boolean ok = serial.connect(
                portName,
                9600,
                this::handleIncomingLine,
                err -> SwingUtilities.invokeLater(() -> {
                    view.onLogMessage("[ERROR] " + err);
                    view.onConnectionChanged(false, err);
                })
        );

        SwingUtilities.invokeLater(() -> {
            if (ok) {
                view.onLogMessage("[INFO] Connected to " + portName + " @ 9600 baud (Arduino resets ~2s)");
                view.onConnectionChanged(true, "Connected to " + portName);
            } else {
                view.onConnectionChanged(false, "Failed to connect to " + portName);
            }
        });
    }

    public void disconnect() {
        serial.disconnect();
        SwingUtilities.invokeLater(() -> {
            view.onLogMessage("[INFO] Disconnected.");
            view.onConnectionChanged(false, "Disconnected");
        });
    }

    public void sendLedOn() {
        send("LED:ON");
    }

    public void sendLedOff() {
        send("LED:OFF");
    }

    public void sendModeAuto() {
        send("MODE:AUTO");
    }

    public void sendModeManual() {
        send("MODE:MANUAL");
    }

    public void sendRgb(int r, int g, int b) {
        send("RGB:" + clamp(r) + "," + clamp(g) + "," + clamp(b));
    }

    public void requestStatus() {
        send("STATUS?");
    }

    private void send(String cmd) {
        if (!serial.isConnected()) {
            SwingUtilities.invokeLater(() -> view.onLogMessage("[WARN] Not connected. Ignored: " + cmd));
            return;
        }
        boolean sent = serial.sendLine(cmd);
        SwingUtilities.invokeLater(() -> {
            if (sent) {
                view.onLogMessage("TX -> " + cmd);
            } else {
                view.onLogMessage("[ERROR] Failed sending: " + cmd);
            }
        });
    }

    private void handleIncomingLine(String line) {
        SwingUtilities.invokeLater(() -> {
            view.onLogMessage("RX <- " + line);

            if (line.startsWith("POT:")) {
                try {
                    int val = Integer.parseInt(line.substring(4).trim());
                    view.onPotentiometerUpdated(Math.max(0, Math.min(1023, val)));
                } catch (NumberFormatException ex) {
                    view.onLogMessage("[WARN] Invalid POT reading: " + line);
                }
            } else if (line.startsWith("ACK:") || line.startsWith("STATUS:") || line.startsWith("ERR:")) {
                view.onStateUpdated(line);
            } else {
                view.onLogMessage("[WARN] Unrecognized message: " + line);
            }
        });
    }

    private int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }
}
