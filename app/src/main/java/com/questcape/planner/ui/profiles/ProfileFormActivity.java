package com.questcape.planner.ui.profiles;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.questcape.core.hiscores.RuneScapeName;
import com.questcape.core.model.PlayerStats;
import com.questcape.planner.AppContainer;
import com.questcape.planner.QuestCapeApplication;
import com.questcape.planner.R;
import com.questcape.planner.data.HiscoresClient;
import com.questcape.planner.data.HiscoresLookupException;
import com.questcape.planner.data.Profile;
import com.questcape.planner.data.ProfileRepository;
import com.questcape.planner.databinding.ActivityProfileFormBinding;
import com.questcape.planner.ui.common.AppExecutors;
import com.questcape.planner.ui.dashboard.DashboardActivity;

/**
 * Shared create/edit form. Creating a profile requires a label and RuneScape
 * username, then looks the character up on the highscores before saving.
 * Edit mode can rename freely; changing the username triggers a fresh lookup and
 * resets the plan/checklist for the new character.
 */
public final class ProfileFormActivity extends AppCompatActivity {
    private static final String EXTRA_PROFILE_ID = "com.questcape.planner.extra.EDIT_PROFILE_ID";

    private ActivityProfileFormBinding binding;
    private ProfileRepository repository;
    private HiscoresClient hiscoresClient;
    private AppExecutors executors;

    private Profile originalProfile;
    private boolean lookupInFlight;

    public static Intent newCreateIntent(Context context) {
        return new Intent(context, ProfileFormActivity.class);
    }

    public static Intent newEditIntent(Context context, String profileId) {
        return new Intent(context, ProfileFormActivity.class).putExtra(EXTRA_PROFILE_ID, profileId);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AppContainer container = QuestCapeApplication.container(this);
        repository = container.profileRepository();
        hiscoresClient = container.hiscoresClient();
        executors = container.executors();

        String editingId = getIntent().getStringExtra(EXTRA_PROFILE_ID);
        if (editingId != null) {
            originalProfile = repository.getProfile(editingId);
            if (originalProfile == null) {
                finish();
                return;
            }
        }

        binding = ActivityProfileFormBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        boolean editing = originalProfile != null;
        binding.toolbar.setTitle(editing ? R.string.profile_form_edit_title : R.string.profile_form_create_title);
        binding.formIntro.setText(editing ? R.string.profile_form_intro_edit : R.string.profile_form_intro_create);
        binding.submitButton.setText(editing ? R.string.form_submit_edit : R.string.form_submit_create);
        binding.saveOfflineButton.setText(editing
                ? R.string.form_save_offline_edit : R.string.form_save_offline_create);
        if (editing) {
            binding.profileNameInput.setText(originalProfile.name());
            binding.usernameInput.setText(originalProfile.username());
            binding.profileNameInput.setSelection(binding.profileNameInput.getText().length());
        }

        binding.submitButton.setOnClickListener(v -> onSubmit());
        binding.saveOfflineButton.setOnClickListener(v -> saveWithoutLookup());
        binding.usernameInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                onSubmit();
                return true;
            }
            return false;
        });
    }

    private void onSubmit() {
        if (lookupInFlight) {
            return;
        }
        ValidInput input = validateInputs();
        if (input == null) {
            return;
        }
        hideKeyboard();
        clearError();
        showOfflineOption(false);

        // Same character: rename/case change only, no network round-trip needed.
        if (originalProfile != null
                && originalProfile.hasStats()
                && input.username.equalsIgnoreCase(originalProfile.username())) {
            Profile updated = repository.updateIdentity(originalProfile.id(), input.name, input.username);
            if (updated != null) {
                finish();
            }
            return;
        }
        lookupAndSave(input);
    }

    private void lookupAndSave(final ValidInput input) {
        lookupInFlight = true;
        setLoadingUi(true);
        executors.io(() -> {
            try {
                PlayerStats stats = hiscoresClient.fetch(input.username);
                executors.main(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    lookupInFlight = false;
                    long now = System.currentTimeMillis();
                    if (originalProfile == null) {
                        Profile created = repository.createProfile(input.name, input.username, stats, now);
                        startActivity(DashboardActivity.intentFor(this, created.id()));
                        finish();
                    } else {
                        repository.replaceCharacter(originalProfile.id(), input.name, input.username, stats, now);
                        finish();
                    }
                });
            } catch (HiscoresLookupException e) {
                executors.main(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    lookupInFlight = false;
                    setLoadingUi(false);
                    showError(e.getMessage());
                    showOfflineOption(true);
                });
            }
        });
    }

    private void saveWithoutLookup() {
        if (lookupInFlight) {
            return;
        }
        ValidInput input = validateInputs();
        if (input == null) {
            return;
        }
        hideKeyboard();
        long now = System.currentTimeMillis();
        if (originalProfile == null) {
            Profile created = repository.createProfile(input.name, input.username, null, now);
            startActivity(DashboardActivity.intentFor(this, created.id()));
        } else {
            repository.replaceCharacter(originalProfile.id(), input.name, input.username, null, now);
        }
        finish();
    }

    private ValidInput validateInputs() {
        binding.profileNameLayout.setError(null);
        binding.usernameLayout.setError(null);

        String name = textOf(binding.profileNameInput).trim();
        String username = RuneScapeName.normalize(textOf(binding.usernameInput));
        boolean valid = true;
        if (name.isEmpty()) {
            binding.profileNameLayout.setError(getString(R.string.error_profile_name_required));
            valid = false;
        }
        if (!RuneScapeName.isValid(username)) {
            binding.usernameLayout.setError(getString(R.string.error_username_invalid));
            valid = false;
        }
        return valid ? new ValidInput(name, username) : null;
    }

    private void setLoadingUi(boolean loading) {
        binding.progressIndicator.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.submitButton.setEnabled(!loading);
        binding.saveOfflineButton.setEnabled(!loading);
        binding.profileNameInput.setEnabled(!loading);
        binding.usernameInput.setEnabled(!loading);
        binding.submitButton.setText(loading
                ? R.string.form_submitting
                : (originalProfile != null ? R.string.form_submit_edit : R.string.form_submit_create));
        if (loading) {
            showOfflineOption(false);
        }
    }

    private void showError(String message) {
        binding.errorText.setText(message);
        binding.errorCard.setVisibility(View.VISIBLE);
    }

    private void clearError() {
        binding.errorCard.setVisibility(View.GONE);
        binding.errorText.setText("");
    }

    private void showOfflineOption(boolean visible) {
        int visibility = visible ? View.VISIBLE : View.GONE;
        binding.offlineHint.setVisibility(visibility);
        binding.saveOfflineButton.setVisibility(visibility);
    }

    private void hideKeyboard() {
        View focus = getCurrentFocus();
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (focus != null && imm != null) {
            imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
        }
    }

    private static String textOf(TextView view) {
        CharSequence text = view.getText();
        return text == null ? "" : text.toString();
    }

    private static final class ValidInput {
        final String name;
        final String username;

        ValidInput(String name, String username) {
            this.name = name;
            this.username = username;
        }
    }
}
