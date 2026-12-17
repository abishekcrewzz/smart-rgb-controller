import com.fazecast.jSerialComm.SerialPort;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

public class SerialManager {
    private SerialPort port;
    private Thread readerThread;
    private volatile boolean running = false;

    public SerialPort[] listAvailablePorts() {
        return SerialPort.getCommPorts();
    }

    public synchronized boolean connect(String systemPortName, int baudRate,
                                        Consumer<String> onLine,
                                        Consumer<String> onError) {
        disconnect();
        try {
            SerialPort candidate = SerialPort.getCommPort(systemPortName);
            candidate.setComPortParameters(baudRate, 8, SerialPort.ONE_STOP_BIT, SerialPort.NO_PARITY);
            candidate.setComPortTimeouts(SerialPort.TIMEOUT_READ_SEMI_BLOCKING, 100, 0);

            if (!candidate.openPort()) {
                onError.accept("Could not open " + systemPortName + " (close Arduino Serial Monitor first).");
                return false;
            }

            this.port = candidate;
            this.running = true;

            readerThread = new Thread(() -> readLoop(candidate, onLine, onError), "SerialReaderThread");
            readerThread.setDaemon(true);
            readerThread.start();
            return true;
        } catch (Exception ex) {
            onError.accept("Connection failed: " + ex.getMessage());
            disconnect();
            return false;
        }
    }

    private void readLoop(SerialPort activePort, Consumer<String> onLine, Consumer<String> onError) {
        byte[] buffer = new byte[256];
        StringBuilder lineBuilder = new StringBuilder();

        while (running && activePort.isOpen()) {
            int numRead = activePort.readBytes(buffer, buffer.length);
            if (numRead < 0) {
                if (running) {
                    onError.accept("Serial device disconnected.");
                }
                break;
            }
            if (numRead > 0) {
                String chunk = new String(buffer, 0, numRead, StandardCharsets.UTF_8);
                for (int i = 0; i < chunk.length(); i++) {
                    char ch = chunk.charAt(i);
                    if (ch == '\r') {
                        continue;
                    }
                    if (ch == '\n') {
                        String line = lineBuilder.toString().trim();
                        lineBuilder.setLength(0);
                        if (!line.isEmpty()) {
                            onLine.accept(line);
                        }
                    } else if (lineBuilder.length() < 128) {
                        lineBuilder.append(ch);
                    }
                }
            }
        }

        if (running) {
            running = false;
            try {
                activePort.closePort();
            } catch (Exception ignored) {
            }
            synchronized (this) {
                if (this.port == activePort) {
                    this.port = null;
                }
            }
        }
    }

    public synchronized boolean sendLine(String command) {
        if (port == null || !port.isOpen()) {
            return false;
        }
        try {
            byte[] data = (command + "\n").getBytes(StandardCharsets.UTF_8);
            int written = port.writeBytes(data, data.length);
            return written == data.length;
        } catch (Exception ex) {
            return false;
        }
    }

    public synchronized boolean isConnected() {
        return port != null && port.isOpen();
    }

    public synchronized void disconnect() {
        running = false;
        SerialPort active = this.port;
        this.port = null;
        if (active != null) {
            try {
                active.closePort();
            } catch (Exception ignored) {
            }
        }
        if (readerThread != null) {
            readerThread.interrupt();
            readerThread = null;
        }
    }
}
