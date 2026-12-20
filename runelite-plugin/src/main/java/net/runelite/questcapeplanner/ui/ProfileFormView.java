package net.runelite.questcapeplanner.ui;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

/**
 * Inline create/edit profile form for the sidebar: profile name + RuneScape
 * username, inline validation, lookup progress/errors and an offline-save option.
 */
final class ProfileFormView extends JPanel {
    interface Listener {
        void onSubmit();

        void onSaveOffline();

        void onCancel();
    }

    private final boolean editing;
    private final JTextField nameField;
    private final JTextField usernameField;
    private final JLabel nameError;
    private final JLabel usernameError;
    private final RoundedPanel errorCard;
    private final JLabel errorText;
    private final JLabel loadingLabel;
    private final FlatButton submitButton;
    private final FlatButton offlineButton;
    private final JLabel offlineHint;
    private boolean loading;

    ProfileFormView(boolean editing, String initialName, String initialUsername, Listener listener) {
        this.editing = editing;
        setOpaque(false);
        setLayout(new VStackLayout(10));
        setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));

        add(Ui.appHeader());

        RoundedPanel card = RoundedPanel.surface(7, 11);
        card.add(Ui.eyebrow(editing ? "EDIT PROFILE" : "NEW PROFILE"));
        card.add(Ui.rich(Ui.esc(editing ? "Edit character profile" : "Create a character profile"),
                QuestFonts.bold(13f), Palette.TEXT, Ui.WIDTH_CARD));
        card.add(Ui.rich(Ui.esc(editing
                        ? "Rename the profile, or change the RuneScape username to plan a different character. Changing the username resets its plan and checklist."
                        : "Profiles keep separate characters, plans and checklists. Start with a label and your RuneScape username."),
                QuestFonts.regular(9.5f), Palette.TEXT2, Ui.WIDTH_CARD));

        card.add(Ui.vspace(2));
        card.add(Ui.label("Profile name", QuestFonts.bold(9.5f), Palette.TEXT2));
        nameField = Ui.textField(40);
        card.add(nameField);
        nameError = errorLabel();
        card.add(nameError);

        card.add(Ui.vspace(2));
        card.add(Ui.label("RuneScape username (RSN)", QuestFonts.bold(9.5f), Palette.TEXT2));
        usernameField = Ui.textField(12);
        card.add(usernameField);
        card.add(Ui.rich(Ui.esc("Looked up on the official OSRS highscores."),
                QuestFonts.regular(8.5f), Palette.TEXT3, Ui.WIDTH_CARD));
        usernameError = errorLabel();
        card.add(usernameError);

        errorCard = new RoundedPanel(Palette.ERROR_CONTAINER, Palette.ERROR_BORDER, 10, 4,
                new java.awt.Insets(8, 8, 8, 8));
        errorCard.add(Ui.label(Ui.ICO_INFO + "  HIGHSCORES LOOKUP FAILED",
                QuestFonts.bold(9f), Palette.ERROR));
        errorText = Ui.rich("", QuestFonts.regular(9.5f), Palette.ERROR, 164);
        errorCard.add(errorText);
        errorCard.setVisible(false);
        card.add(errorCard);

        loadingLabel = Ui.label(Ui.ICO_REFRESH + "  Looking up highscores...",
                QuestFonts.bold(10f), Palette.TEAL);
        loadingLabel.setVisible(false);
        card.add(loadingLabel);

        submitButton = FlatButton.primary(baseSubmitText());
        submitButton.addActionListener(e -> submit(listener));
        card.add(submitButton);

        offlineHint = Ui.rich(Ui.esc("You can look up the highscores later from the plan screen."),
                QuestFonts.regular(8.5f), Palette.TEXT3, Ui.WIDTH_CARD);
        offlineHint.setVisible(false);
        card.add(offlineHint);

        offlineButton = FlatButton.outline("Save without highscores");
        offlineButton.addActionListener(e -> listener.onSaveOffline());
        offlineButton.setVisible(false);
        card.add(offlineButton);

        FlatButton cancelButton = FlatButton.ghost("Cancel", Palette.TEXT2);
        cancelButton.addActionListener(e -> listener.onCancel());
        card.add(cancelButton);

        add(card);

        if (editing) {
            nameField.setText(initialName == null ? "" : initialName);
            usernameField.setText(initialUsername == null ? "" : initialUsername);
        }
        nameField.addActionListener(e -> usernameField.requestFocusInWindow());
        usernameField.addActionListener(e -> submit(listener));
        nameField.addFocusListener(selectAllOnFocus(nameField));
        usernameField.addFocusListener(selectAllOnFocus(usernameField));
    }

    private String baseSubmitText() {
        return editing ? "Save changes" : Ui.ICO_REFRESH + "  Look up & build plan";
    }

    private void submit(Listener listener) {
        if (loading) {
            return;
        }
        listener.onSubmit();
    }

    private static String textOf(JTextField field) {
        String text = field.getText();
        return text == null ? "" : text;
    }

    private static JLabel errorLabel() {
        JLabel label = Ui.rich("", QuestFonts.regular(9f), Palette.ERROR, Ui.WIDTH_CARD);
        label.setVisible(false);
        return label;
    }

    private static FocusAdapter selectAllOnFocus(JTextField field) {
        return new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                field.selectAll();
            }
        };
    }

    String profileName() {
        return textOf(nameField);
    }

    String username() {
        return textOf(usernameField);
    }

    void clearFieldErrors() {
        nameError.setVisible(false);
        usernameError.setVisible(false);
        revalidate();
        repaint();
    }

    void setNameError(String message) {
        setFieldError(nameError, message);
    }

    void setUsernameError(String message) {
        setFieldError(usernameError, message);
    }

    private void setFieldError(JLabel label, String message) {
        if (message == null || message.isEmpty()) {
            label.setVisible(false);
        } else {
            label.setText(htmlError(message));
            label.setVisible(true);
        }
        revalidate();
        repaint();
    }

    private static String htmlError(String message) {
        return "<html><body style='width:" + Ui.WIDTH_CARD + "px; margin:0; padding:0;'>"
                + Ui.esc(message) + "</body></html>";
    }

    void clearLookupError() {
        errorCard.setVisible(false);
        errorText.setText("");
        revalidate();
        repaint();
    }

    void showLookupError(String message) {
        errorText.setText("<html><body style='width:164px; margin:0; padding:0;'>"
                + Ui.esc(message) + "</body></html>");
        errorCard.setVisible(true);
        revalidate();
        repaint();
    }

    void showOfflineOption(boolean visible) {
        offlineHint.setVisible(visible);
        offlineButton.setVisible(visible);
        revalidate();
        repaint();
    }

    void setLoading(boolean loading) {
        this.loading = loading;
        nameField.setEnabled(!loading);
        usernameField.setEnabled(!loading);
        submitButton.setEnabled(!loading);
        submitButton.setText(loading ? "Looking up highscores..." : baseSubmitText());
        offlineButton.setEnabled(!loading);
        if (loading) {
            loadingLabel.setVisible(true);
            offlineHint.setVisible(false);
            offlineButton.setVisible(false);
        } else {
            loadingLabel.setVisible(false);
        }
        revalidate();
        repaint();
    }

    /** Focuses the first empty field when the form is first shown. */
    void focusFirstField() {
        Runnable focus = () -> {
            if (profileName().trim().isEmpty()) {
                nameField.requestFocusInWindow();
            } else {
                usernameField.requestFocusInWindow();
            }
        };
        javax.swing.SwingUtilities.invokeLater(focus);
    }
}
