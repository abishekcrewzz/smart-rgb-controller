import com.fazecast.jSerialComm.SerialPort;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class MainFrame extends JFrame implements AppController.ViewListener {
    private static class PortItem {
        final String systemName;
        final String display;

        PortItem(String systemName, String display) {
            this.systemName = systemName;
            this.display = display;
        }

        @Override
        public String toString() {
            return display;
        }
    }

    private final AppController controller;

    private final JComboBox<PortItem> portBox = new JComboBox<>();
    private final JButton refreshBtn = new JButton("Refresh");
    private final JButton connectBtn = new JButton("Connect");
    private final JLabel statusLabel = new JLabel("Disconnected");

    private final JProgressBar potBar = new JProgressBar(0, 1023);
    private final JLabel potValueLabel = new JLabel("0 / 1023 (0%)");

    private final JSlider redSlider = new JSlider(0, 255, 255);
    private final JSlider greenSlider = new JSlider(0, 255, 120);
    private final JSlider blueSlider = new JSlider(0, 255, 0);
    private final JLabel rgbTextLabel = new JLabel("R: 255  G: 120  B: 0");
    private final JPanel colorPreview = new JPanel();

    private final JButton ledOnBtn = new JButton("LED ON");
    private final JButton ledOffBtn = new JButton("LED OFF");
    private final JButton modeAutoBtn = new JButton("AUTO (Knob)");
    private final JButton modeManualBtn = new JButton("MANUAL (RGB)");
    private final JButton applyRgbBtn = new JButton("Send RGB");
    private final JButton statusBtn = new JButton("Get Status");

    private final JTextArea logArea = new JTextArea(8, 45);
    private boolean connected = false;

    public MainFrame() {
        super("Smart RGB LED Controller (Arduino + Java Swing)");
        controller = new AppController(this);

        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                controller.disconnect();
                dispose();
                System.exit(0);
            }
        });

        setLayout(new BorderLayout(10, 10));
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(new EmptyBorder(12, 12, 12, 12));
        setContentPane(root);

        root.add(buildConnectionPanel(), BorderLayout.NORTH);
        root.add(buildCenterPanel(), BorderLayout.CENTER);
        root.add(buildLogPanel(), BorderLayout.SOUTH);

        setControlsEnabled(false);
        refreshPorts();

        pack();
        setMinimumSize(new Dimension(640, 560));
        setLocationRelativeTo(null);
    }

    private JPanel buildConnectionPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 6));
        panel.setBorder(BorderFactory.createTitledBorder("USB Serial Connection"));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        left.add(new JLabel("Port:"));
        portBox.setPreferredSize(new Dimension(250, 26));
        left.add(portBox);
        left.add(refreshBtn);
        left.add(connectBtn);

        statusLabel.setForeground(new Color(160, 40, 40));
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.BOLD));

        panel.add(left, BorderLayout.CENTER);
        panel.add(statusLabel, BorderLayout.SOUTH);

        refreshBtn.addActionListener(e -> refreshPorts());
        connectBtn.addActionListener(e -> {
            if (!connected) {
                PortItem selected = (PortItem) portBox.getSelectedItem();
                controller.connect(selected != null ? selected.systemName : null);
            } else {
                controller.disconnect();
            }
        });
        return panel;
    }

    private JPanel buildCenterPanel() {
        JPanel center = new JPanel();
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        JPanel potPanel = new JPanel(new BorderLayout(8, 6));
        potPanel.setBorder(BorderFactory.createTitledBorder("Live Sensor Telemetry (Potentiometer A0)"));
        potBar.setValue(0);
        potBar.setStringPainted(true);
        potPanel.add(potBar, BorderLayout.CENTER);
        potPanel.add(potValueLabel, BorderLayout.EAST);
        center.add(potPanel);

        JPanel btnPanel = new JPanel(new GridLayout(1, 5, 6, 6));
        btnPanel.setBorder(BorderFactory.createTitledBorder("Quick Controls"));
        btnPanel.add(ledOnBtn);
        btnPanel.add(ledOffBtn);
        btnPanel.add(modeAutoBtn);
        btnPanel.add(modeManualBtn);
        btnPanel.add(statusBtn);
        center.add(btnPanel);

        ledOnBtn.addActionListener(e -> controller.sendLedOn());
        ledOffBtn.addActionListener(e -> controller.sendLedOff());
        modeAutoBtn.addActionListener(e -> controller.sendModeAuto());
        modeManualBtn.addActionListener(e -> controller.sendModeManual());
        statusBtn.addActionListener(e -> controller.requestStatus());

        JPanel rgbPanel = new JPanel(new BorderLayout(10, 6));
        rgbPanel.setBorder(BorderFactory.createTitledBorder("Manual RGB Control"));

        JPanel sliders = new JPanel(new GridLayout(3, 2, 6, 6));
        sliders.add(new JLabel("Red (0-255):"));
        sliders.add(redSlider);
        sliders.add(new JLabel("Green (0-255):"));
        sliders.add(greenSlider);
        sliders.add(new JLabel("Blue (0-255):"));
        sliders.add(blueSlider);

        colorPreview.setPreferredSize(new Dimension(95, 70));
        colorPreview.setBorder(BorderFactory.createLineBorder(Color.DARK_GRAY));
        updateColorPreview();

        JPanel rgbFooter = new JPanel(new BorderLayout(6, 0));
        rgbFooter.add(rgbTextLabel, BorderLayout.WEST);
        rgbFooter.add(applyRgbBtn, BorderLayout.EAST);

        rgbPanel.add(sliders, BorderLayout.CENTER);
        rgbPanel.add(colorPreview, BorderLayout.EAST);
        rgbPanel.add(rgbFooter, BorderLayout.SOUTH);
        center.add(rgbPanel);

        redSlider.addChangeListener(e -> updateColorPreview());
        greenSlider.addChangeListener(e -> updateColorPreview());
        blueSlider.addChangeListener(e -> updateColorPreview());
        applyRgbBtn.addActionListener(e -> controller.sendRgb(
                redSlider.getValue(), greenSlider.getValue(), blueSlider.getValue()
        ));

        return center;
    }

    private JPanel buildLogPanel() {
        JPanel panel = new JPanel(new BorderLayout(4, 4));
        panel.setBorder(BorderFactory.createTitledBorder("Serial Monitor Log"));
        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        panel.add(new JScrollPane(logArea), BorderLayout.CENTER);

        JButton clearBtn = new JButton("Clear Log");
        clearBtn.addActionListener(e -> logArea.setText(""));
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        bottom.add(clearBtn);
        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    private void refreshPorts() {
        portBox.removeAllItems();
        SerialPort[] ports = controller.getPorts();
        for (SerialPort p : ports) {
            String sys = p.getSystemPortName();
            String desc = p.getDescriptivePortName();
            portBox.addItem(new PortItem(sys, sys + " - " + desc));
        }
        if (ports.length == 0) {
            onLogMessage("[INFO] No serial ports detected. Plug in Arduino and click Refresh.");
        }
    }

    private void updateColorPreview() {
        int r = redSlider.getValue();
        int g = greenSlider.getValue();
        int b = blueSlider.getValue();
        rgbTextLabel.setText("R: " + r + "  G: " + g + "  B: " + b);
        colorPreview.setBackground(new Color(r, g, b));
    }

    private void setControlsEnabled(boolean enabled) {
        ledOnBtn.setEnabled(enabled);
        ledOffBtn.setEnabled(enabled);
        modeAutoBtn.setEnabled(enabled);
        modeManualBtn.setEnabled(enabled);
        applyRgbBtn.setEnabled(enabled);
        statusBtn.setEnabled(enabled);
    }

    @Override
    public void onConnectionChanged(boolean isConnected, String message) {
        this.connected = isConnected;
        connectBtn.setText(isConnected ? "Disconnect" : "Connect");
        portBox.setEnabled(!isConnected);
        refreshBtn.setEnabled(!isConnected);
        setControlsEnabled(isConnected);
        statusLabel.setText(message);
        statusLabel.setForeground(isConnected ? new Color(20, 120, 40) : new Color(160, 40, 40));
    }

    @Override
    public void onPotentiometerUpdated(int value) {
        int pct = Math.round((value / 1023.0f) * 100.0f);
        potBar.setValue(value);
        potValueLabel.setText(value + " / 1023 (" + pct + "%)");
    }

    @Override
    public void onStateUpdated(String statusText) {
        statusLabel.setText("Device: " + statusText);
    }

    @Override
    public void onLogMessage(String line) {
        logArea.append(line + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }
}
