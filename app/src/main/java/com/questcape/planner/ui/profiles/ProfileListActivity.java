package com.questcape.planner.ui.profiles;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.questcape.core.plan.QuestCapePlanner;
import com.questcape.core.requirements.QuestCapeRequirements;
import com.questcape.planner.AppContainer;
import com.questcape.planner.QuestCapeApplication;
import com.questcape.planner.R;
import com.questcape.planner.data.Profile;
import com.questcape.planner.data.ProfileRepository;
import com.questcape.planner.databinding.ActivityProfileListBinding;
import com.questcape.planner.ui.dashboard.DashboardActivity;

import java.util.List;

/**
 * Launcher screen: lists character profiles and requires creating one before any
 * highscores lookup or plan can exist.
 */
public final class ProfileListActivity extends AppCompatActivity {
    private ActivityProfileListBinding binding;
    private ProfileRepository repository;
    private ProfileListAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AppContainer container = QuestCapeApplication.container(this);
        repository = container.profileRepository();
        QuestCapePlanner planner = container.planner();
        QuestCapeRequirements requirements = container.requirements();

        binding = ActivityProfileListBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        adapter = new ProfileListAdapter(new ProfileListAdapter.Listener() {
            @Override
            public void onProfileClicked(Profile profile) {
                repository.setActiveProfile(profile.id());
                startActivity(DashboardActivity.intentFor(ProfileListActivity.this, profile.id()));
            }

            @Override
            public void onEditProfile(Profile profile) {
                startActivity(ProfileFormActivity.newEditIntent(ProfileListActivity.this, profile.id()));
            }

            @Override
            public void onDeleteProfile(Profile profile) {
                confirmDelete(profile);
            }
        }, planner, requirements);

        binding.profileList.setLayoutManager(new LinearLayoutManager(this));
        binding.profileList.setAdapter(adapter);

        View.OnClickListener createProfile = v ->
                startActivity(ProfileFormActivity.newCreateIntent(this));
        binding.emptyCreateButton.setOnClickListener(createProfile);
        binding.newProfileFab.setOnClickListener(createProfile);
    }

    @Override
    protected void onResume() {
        super.onResume();
        reloadProfiles();
    }

    private void reloadProfiles() {
        List<Profile> profiles = repository.getProfiles();
        adapter.submit(profiles);
        boolean empty = profiles.isEmpty();
        binding.emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.profileList.setVisibility(empty ? View.GONE : View.VISIBLE);
        binding.charactersEyebrow.setVisibility(empty ? View.GONE : View.VISIBLE);
        binding.newProfileFab.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void confirmDelete(Profile profile) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.delete_profile_dialog_title, profile.name()))
                .setMessage(R.string.delete_profile_dialog_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, (dialog, which) -> {
                    if (repository.deleteProfile(profile.id())) {
                        reloadProfiles();
                        Snackbar.make(binding.getRoot(), R.string.profile_deleted_snackbar,
                                Snackbar.LENGTH_SHORT).show();
                    }
                })
                .show();
    }
}
