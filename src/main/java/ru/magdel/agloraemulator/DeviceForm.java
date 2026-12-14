package ru.magdel.agloraemulator;

import ru.magdel.agloraemulator.emulator.DeviceTrack;
import ru.magdel.agloraemulator.emulator.AgloraClient;

import javax.swing.*;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

public class DeviceForm extends JFrame {
    private final JButton buttonLocal = new JButton("Start");
    private final JTextField textFieldId = new JTextField("PA1GLX22001", 14);
    private final JTextField textFieldPort = new JTextField("COM14", 14);
    private final JLabel lStatus = new JLabel("Label with status");
    private final JCheckBox cbCompact = new JCheckBox("Compact protocol", true);
    private final DeviceTrack devTrack;
    private AgloraClient client;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new DeviceForm().setVisible(true));
    }

    public DeviceForm() {
        setTitle("AGLoRa Emulator");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setContentPane(createContentPane());
        pack();

        devTrack = new DeviceTrack(getClass().getResourceAsStream("/data/round1.txt"));
        devTrack.start();

        buttonLocal.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (client != null) {
                    devTrack.unregisterListener(client);
                    client.stop();
                    buttonLocal.setText("Start");
                    client = null;
                } else {
                    client = new AgloraClient(textFieldPort.getText(), textFieldId.getText(), lStatus, cbCompact,
                            devTrack.getStartPoint());
                    devTrack.registerListener(client);
                    client.start();
                    buttonLocal.setText("Stop");
                }
            }
        });
    }

    private JPanel createContentPane() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        GridBagConstraints cell = new GridBagConstraints();
        cell.insets = new Insets(3, 5, 3, 5);
        cell.fill = GridBagConstraints.HORIZONTAL;
        cell.gridx = 0;
        cell.gridy = 0;
        cell.gridheight = 3;
        panel.add(buttonLocal, cell);

        cell.gridx = 1;
        cell.gridheight = 1;
        cell.weightx = 1.0;
        cell.weighty = 1.0;
        panel.add(textFieldId, cell);
        cell.gridy = 2;
        panel.add(textFieldPort, cell);

        cell.gridx = 2;
        cell.gridy = 0;
        cell.weightx = 0.0;
        cell.fill = GridBagConstraints.NONE;
        cell.anchor = GridBagConstraints.LINE_START;
        panel.add(cbCompact, cell);
        cell.gridy = 1;
        panel.add(lStatus, cell);

        return panel;
    }
}
