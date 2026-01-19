package service;

import javax.swing.*;
import java.awt.*;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

/**
 * Launches a Swing window that runs a Java process and streams its output
 * (STDOUT and STDERR) into a text area.
 */
public class Window implements Runnable {

    protected Monitor monitor;
    protected int windowIndex;
    protected String classpath;
    protected String mainClassName;
    protected String logFilePath;
    private final String routePolicy;
    private final String arrivalModel;

    public Window(Monitor monitor,
                  int windowIndex,
                  String classpath,
                  String mainClassName,
                  String logFilePath,
                  String routePolicy,
                  String arrivalModel) {

        this.monitor = monitor;
        this.windowIndex = windowIndex;
        this.classpath = classpath;
        this.mainClassName = mainClassName;
        this.logFilePath = logFilePath;
        this.routePolicy = routePolicy;
        this.arrivalModel = arrivalModel;
    }

    @Override
    public void run() {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = createProcessFrame();
            JTextArea textArea = createOutputTextArea();
            JScrollPane scrollPane = new JScrollPane(textArea);

            frame.setContentPane(scrollPane);
            frame.setSize(500, 250);

            positionFrameInGrid(frame, windowIndex, 3);

            frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            frame.setVisible(true);

            new Thread(() -> runProcessAndPipeOutput(frame, textArea)).start();
        });
    }


    private JFrame createProcessFrame() {
        return new JFrame(mainClassName);
    }

    private JTextArea createOutputTextArea() {
        JTextArea textArea = new JTextArea();
        textArea.setEditable(false);
        textArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        return textArea;
    }

    /**
     * Positions the frame in a simple grid layout on the screen.
     *
     * @param frame       the window to position
     * @param index       index of this window
     * @param totalCols   number of columns in the grid
     */
    private void positionFrameInGrid(JFrame frame, int index, int totalCols) {
        int col = index % totalCols;
        int row = index / totalCols;
        int x = 20 + col * 500;
        int y = 50 + row * 250;
        frame.setLocation(x, y);
    }

    private void runProcessAndPipeOutput(JFrame frame, JTextArea textArea) {

        String loadProperty = System.getProperty("sd.load");
        String tlTimingProperty = System.getProperty("sd.tlTiming");

        String cmdLineForLog = buildCommandLineString(loadProperty, tlTimingProperty);
        appendLine(textArea, "[LAUNCH] " + cmdLineForLog);

        try {
            java.util.List<String> command = buildCommandList(loadProperty, tlTimingProperty);

            ProcessBuilder processBuilder = new ProcessBuilder(command);

            Process process = processBuilder.start();

            Thread standardOutThread = new Thread(
                    () -> readStream(process.getInputStream(), textArea),
                    "Process-standardOutThread-" + mainClassName
            );
            standardOutThread.setDaemon(true);
            standardOutThread.start();

            Thread standardErrorThread = new Thread(
                    () -> readStream(process.getErrorStream(), textArea),
                    "Process-standardErrorThread-" + mainClassName
            );
            standardErrorThread.setDaemon(true);
            standardErrorThread.start();

            // Wait for process to finish
            int exitCode = process.waitFor();
            appendLine(textArea,
                    "[EXIT] Process " + mainClassName + " finished with code " + exitCode
            );

        } catch (IOException | InterruptedException e) {
            appendLine(textArea, "[ERROR] " + e.getMessage());
            e.printStackTrace();
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Builds a human-readable command line string for logging purposes.
     */
    private String buildCommandLineString(String loadProperty, String tlTimingProperty) {
        StringBuilder cmdLineBuilder = new StringBuilder("java ");

        if (routePolicy != null && !routePolicy.isBlank()) {
            cmdLineBuilder.append("-Dsd.routePolicy=").append(routePolicy).append(' ');
        }

        if (arrivalModel != null && !arrivalModel.isBlank()) {
            cmdLineBuilder.append("-Dsd.arrivalModel=").append(arrivalModel).append(' ');
        }

        if (loadProperty != null && !loadProperty.isBlank()) {
            cmdLineBuilder.append("-Dsd.load=").append(loadProperty).append(' ');
        }

        if (tlTimingProperty != null && !tlTimingProperty.isBlank()) {
            cmdLineBuilder.append("-Dsd.tlTiming=").append(tlTimingProperty).append(' ');
        }

        cmdLineBuilder.append("-Dsd.logFile=").append(logFilePath)
                .append(" -cp ").append(classpath)
                .append(' ').append(mainClassName);

        return cmdLineBuilder.toString();
    }

    /**
     * Builds the actual command list passed to ProcessBuilder.
     */
    private java.util.List<String> buildCommandList(String loadProperty, String tlTimingProperty) {
        java.util.List<String> command = new java.util.ArrayList<>();
        command.add("java");

        if (routePolicy != null && !routePolicy.isBlank()) {
            command.add("-Dsd.routePolicy=" + routePolicy);
        }

        if (arrivalModel != null && !arrivalModel.isBlank()) {
            command.add("-Dsd.arrivalModel=" + arrivalModel);
        }

        if (loadProperty != null && !loadProperty.isBlank()) {
            command.add("-Dsd.load=" + loadProperty);
        }

        if (tlTimingProperty != null && !tlTimingProperty.isBlank()) {
            command.add("-Dsd.tlTiming=" + tlTimingProperty);
        }

        command.add("-Dsd.logFile=" + logFilePath);
        command.add("-cp");
        command.add(classpath);
        command.add(mainClassName);

        return command;
    }

    //helpers

    private void readStream(java.io.InputStream inputStream, JTextArea textArea) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
            String line;
            while ((line = reader.readLine()) != null) {
                appendLine(textArea, line);
            }
        } catch (IOException e) {
            appendLine(textArea, "[ERROR reading stream] " + e.getMessage());
        }
    }

    private void appendLine(JTextArea textArea, String line) {
        SwingUtilities.invokeLater(() -> {
            textArea.append(line + "\n");
            textArea.setCaretPosition(textArea.getDocument().getLength());
        });
    }
}