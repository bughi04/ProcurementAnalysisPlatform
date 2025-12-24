package org.example.ai;

import org.example.ai.AIAssistantService;
import org.example.theme.ThemeManager;
import org.example.util.SoundManager;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

public class AIAssistantPanel extends JPanel {
    private JTextArea responseArea;
    private JTextField queryField;
    private JButton askButton;
    private JButton clearButton;
    private JComboBox<String> sampleQuestionsCombo;
    private AIAssistantService aiService;

    private List<String> queryHistory;
    private int historyIndex = -1;
    private static final String[] SAMPLE_QUESTIONS = {
            "Select a sample question...",
            "Show me a summary of the procurement data",
            "What are the top 5 categories by value?",
            "Which sectors have the most contracts?",
            "Are there any unusual patterns in the data?",
            "What recommendations do you have for our procurement?",
            "Tell me about CPV code 45000000",
            "What is the value distribution across categories?",
            "Show me the top 10 most expensive items"
    };
    public AIAssistantPanel() {
        this.aiService = new AIAssistantService();
        this.queryHistory = new ArrayList<>();
        initializeUI();
    }
    private void initializeUI() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        setBackground(ThemeManager.getCurrentTheme().getBackgroundColor());

        JPanel inputPanel = new JPanel(new BorderLayout(5, 0));
        inputPanel.setBackground(ThemeManager.getCurrentTheme().getPanelColor());
        inputPanel.setBorder(ThemeManager.createThemedBorder());

        queryField = new JTextField();
        queryField.setFont(new Font("Arial", Font.PLAIN, 14));
        queryField.setBackground(ThemeManager.getCurrentTheme().getPanelColor());
        queryField.setForeground(ThemeManager.getCurrentTheme().getTextColor());
        queryField.setCaretColor(ThemeManager.getCurrentTheme().getTextColor());
        queryField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemeManager.getCurrentTheme().getBorderColor()),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)
        ));
        queryField.setToolTipText("Ask a question about your procurement data");

        queryField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_UP) {
                    navigateHistory(-1); // Up arrow
                } else if (e.getKeyCode() == KeyEvent.VK_DOWN) {
                    navigateHistory(1); // Down arrow
                }
            }
        });

        askButton = new JButton("Ask");
        askButton.setFont(new Font("Arial", Font.BOLD, 14));
        askButton.setBackground(ThemeManager.getCurrentTheme().getAccentColor());
        askButton.setForeground(Color.WHITE);
        askButton.setFocusPainted(false);
        askButton.setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));
        askButton.addActionListener(e -> processQuery());

        clearButton = new JButton("Clear");
        clearButton.setFont(new Font("Arial", Font.PLAIN, 14));
        clearButton.setBackground(ThemeManager.getCurrentTheme().getPanelColor());
        clearButton.setForeground(ThemeManager.getCurrentTheme().getTextColor());
        clearButton.setFocusPainted(false);
        clearButton.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        clearButton.addActionListener(e -> clearConversation());

        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        buttonsPanel.setBackground(ThemeManager.getCurrentTheme().getPanelColor());
        buttonsPanel.add(askButton);
        buttonsPanel.add(clearButton);

        inputPanel.add(queryField, BorderLayout.CENTER);
        inputPanel.add(buttonsPanel, BorderLayout.EAST);

        sampleQuestionsCombo = new JComboBox<>(SAMPLE_QUESTIONS);
        sampleQuestionsCombo.setBackground(ThemeManager.getCurrentTheme().getPanelColor());
        sampleQuestionsCombo.setForeground(ThemeManager.getCurrentTheme().getTextColor());
        sampleQuestionsCombo.setFont(new Font("Arial", Font.ITALIC, 12));
        sampleQuestionsCombo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemeManager.getCurrentTheme().getBorderColor()),
                BorderFactory.createEmptyBorder(5, 5, 5, 5)
        ));
        sampleQuestionsCombo.setToolTipText("Select a sample question");
        sampleQuestionsCombo.addActionListener(e -> handleSampleQuestion());

        JPanel topPanel = new JPanel(new BorderLayout(0, 5));
        topPanel.setBackground(ThemeManager.getCurrentTheme().getBackgroundColor());
        topPanel.add(inputPanel, BorderLayout.CENTER);
        topPanel.add(sampleQuestionsCombo, BorderLayout.SOUTH);

        responseArea = new JTextArea();
        responseArea.setEditable(false);
        responseArea.setLineWrap(true);
        responseArea.setWrapStyleWord(true);
        responseArea.setFont(new Font("Arial", Font.PLAIN, 14));
        responseArea.setBackground(ThemeManager.getCurrentTheme().getPanelColor());
        responseArea.setForeground(ThemeManager.getCurrentTheme().getTextColor());
        responseArea.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        responseArea.setText("Welcome to the AI Assistant! I can help you analyze your procurement data.\n\n" +
                "Ask me questions like:\n" +
                "- \"Show me a summary of the procurement data\"\n" +
                "- \"What are the top 5 categories by value?\"\n" +
                "- \"Are there any unusual patterns in the data?\"\n\n" +
                "Or select one of the sample questions below to get started.");

        JScrollPane scrollPane = new JScrollPane(responseArea);
        scrollPane.setBorder(ThemeManager.createThemedBorder());
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        add(topPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);

        queryField.addActionListener(e -> processQuery());
    }

    private void processQuery() {
        String query = queryField.getText().trim();

        if (query.isEmpty()) {
            return;
        }

        queryHistory.add(query);
        historyIndex = queryHistory.size();

        appendToResponse("\n\nYou: " + query + "\n");
        appendToResponse("AI Assistant: Analyzing...");

        SoundManager.playSound(SoundManager.SOUND_BUTTON_CLICK);

        SwingWorker<String, Void> worker = new SwingWorker<>() {
            @Override
            protected String doInBackground() {
                return aiService.processQuery(query);
            }

            @Override
            protected void done() {
                try {
                    String response = get();
                    removeLastLine();
                    appendToResponse("AI Assistant: " + response);

                    SoundManager.playSound(SoundManager.SOUND_SUCCESS);
                } catch (Exception e) {
                    removeLastLine();
                    appendToResponse("AI Assistant: Sorry, I encountered an error while processing your query.");

                    SoundManager.playSound(SoundManager.SOUND_ERROR);
                }
            }
        };

        worker.execute();

        queryField.setText("");
    }

    private void clearConversation() {
        SoundManager.playSound(SoundManager.SOUND_BUTTON_CLICK);

        responseArea.setText("Welcome to the AI Assistant! I can help you analyze your procurement data.\n\n" +
                "Ask me questions like:\n" +
                "- \"Show me a summary of the procurement data\"\n" +
                "- \"What are the top 5 categories by value?\"\n" +
                "- \"Are there any unusual patterns in the data?\"\n\n" +
                "Or select one of the sample questions below to get started.");

        sampleQuestionsCombo.setSelectedIndex(0);
    }

    private void handleSampleQuestion() {
        int selectedIndex = sampleQuestionsCombo.getSelectedIndex();

        if (selectedIndex > 0) {
            String question = SAMPLE_QUESTIONS[selectedIndex];
            queryField.setText(question);

            SoundManager.playSound(SoundManager.SOUND_BUTTON_CLICK);

            queryField.requestFocus();
        }
    }

    private void navigateHistory(int direction) {
        if (queryHistory.isEmpty()) {
            return;
        }

        historyIndex += direction;

        if (historyIndex < 0) {
            historyIndex = 0;
        } else if (historyIndex >= queryHistory.size()) {
            historyIndex = queryHistory.size();
            queryField.setText("");
            return;
        }

        queryField.setText(queryHistory.get(historyIndex));
        queryField.selectAll();
    }

    private void appendToResponse(String text) {
        responseArea.append(text);
        responseArea.setCaretPosition(responseArea.getDocument().getLength());
    }

    private void removeLastLine() {
        String text = responseArea.getText();
        int lastLineIndex = text.lastIndexOf("\n");

        if (lastLineIndex >= 0) {
            responseArea.setText(text.substring(0, lastLineIndex));
            responseArea.setCaretPosition(responseArea.getDocument().getLength());
        }
    }

    public void setDataModel(org.example.model.DataModel dataModel) {
        aiService.setDataModel(dataModel);
    }

    public void updateTheme() {
        setBackground(ThemeManager.getCurrentTheme().getBackgroundColor());

        queryField.setBackground(ThemeManager.getCurrentTheme().getPanelColor());
        queryField.setForeground(ThemeManager.getCurrentTheme().getTextColor());
        queryField.setCaretColor(ThemeManager.getCurrentTheme().getTextColor());
        queryField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemeManager.getCurrentTheme().getBorderColor()),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)
        ));

        askButton.setBackground(ThemeManager.getCurrentTheme().getAccentColor());
        clearButton.setBackground(ThemeManager.getCurrentTheme().getPanelColor());
        clearButton.setForeground(ThemeManager.getCurrentTheme().getTextColor());

        responseArea.setBackground(ThemeManager.getCurrentTheme().getPanelColor());
        responseArea.setForeground(ThemeManager.getCurrentTheme().getTextColor());

        sampleQuestionsCombo.setBackground(ThemeManager.getCurrentTheme().getPanelColor());
        sampleQuestionsCombo.setForeground(ThemeManager.getCurrentTheme().getTextColor());

        Component[] components = getComponents();
        for (Component component : components) {
            if (component instanceof JPanel) {
                ((JPanel) component).setBorder(ThemeManager.createThemedBorder());
            } else if (component instanceof JScrollPane) {
                ((JScrollPane) component).setBorder(ThemeManager.createThemedBorder());
            }
        }

        repaint();
    }
}