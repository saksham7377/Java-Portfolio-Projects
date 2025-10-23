package calculator;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class MainCalculator {
    private JFrame frame;
    private JTextField display;
    private double result = 0;
    private String operator = "";
    private boolean startNewNumber = true;

    public MainCalculator() {
        frame = new JFrame("Calculator - Portfolio");
        display = new JTextField("0");
        display.setHorizontalAlignment(JTextField.RIGHT);
        display.setEditable(false);
        display.setFont(new Font("SansSerif", Font.BOLD, 24));

        JPanel buttonPanel = new JPanel(new GridLayout(4, 4, 5, 5));
        String[] buttons = {
                "7","8","9","/",
                "4","5","6","*",
                "1","2","3","-",
                "0",".","=","+"
        };

        for (String text : buttons) {
            JButton b = new JButton(text);
            b.setFont(new Font("SansSerif", Font.PLAIN, 20));
            b.addActionListener(this::onButtonClick);
            buttonPanel.add(b);
        }

        JButton clear = new JButton("C");
        clear.setFont(new Font("SansSerif", Font.PLAIN, 18));
        clear.addActionListener(e -> {
            result = 0;
            operator = "";
            startNewNumber = true;
            display.setText("0");
        });

        frame.setLayout(new BorderLayout(8,8));
        frame.add(display, BorderLayout.NORTH);
        frame.add(buttonPanel, BorderLayout.CENTER);
        frame.add(clear, BorderLayout.SOUTH);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(320,420);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private void onButtonClick(ActionEvent ae) {
        String cmd = ((JButton)ae.getSource()).getText();
        try {
            if ("0123456789.".contains(cmd)) {
                if (startNewNumber) {
                    display.setText(cmd.equals(".") ? "0." : cmd);
                    startNewNumber = false;
                } else {
                    if (cmd.equals(".") && display.getText().contains(".")) return;
                    display.setText(display.getText() + cmd);
                }
            } else if ("+-*/".contains(cmd)) {
                calculate(Double.parseDouble(display.getText()));
                operator = cmd;
                startNewNumber = true;
            } else if ("=".equals(cmd)) {
                calculate(Double.parseDouble(display.getText()));
                operator = "";
                display.setText(Double.toString(result));
                startNewNumber = true;
            }
        } catch (NumberFormatException ex) {
            // Robust error handling: reset display and inform user
            JOptionPane.showMessageDialog(frame, "Invalid number format", "Error", JOptionPane.ERROR_MESSAGE);
            display.setText("0");
            startNewNumber = true;
        } catch (ArithmeticException ex) {
            JOptionPane.showMessageDialog(frame, ex.getMessage(), "Math Error", JOptionPane.ERROR_MESSAGE);
            display.setText("0");
            startNewNumber = true;
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(frame, "Unexpected error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            display.setText("0");
            startNewNumber = true;
        }
    }

    private void calculate(double x) {
        switch (operator) {
            case "":
                result = x;
                break;
            case "+":
                result = result + x;
                break;
            case "-":
                result = result - x;
                break;
            case "*":
                result = result * x;
                break;
            case "/":
                if (x == 0) throw new ArithmeticException("Division by zero");
                result = result / x;
                break;
        }
    }

    public static void main(String[] args) {
        // Ensure Swing runs on EDT
        SwingUtilities.invokeLater(MainCalculator::new);
    }
}
