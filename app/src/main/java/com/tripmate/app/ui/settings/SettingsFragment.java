package com.tripmate.app.ui.settings;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.tripmate.app.R;
import com.tripmate.app.data.repository.TripRepository;
import com.tripmate.app.databinding.FragmentSettingsBinding;
import com.tripmate.app.viewmodel.ExploreViewModel;
import com.tripmate.app.viewmodel.TripViewModel;

/**
 * Ayarlar Ekranı: Karanlık/Aydınlık tema anahtarı (SharedPreferences + AppCompatDelegate)
 * ve 81 il verisini yeniden senkronize etme seçeneği.
 */
public class SettingsFragment extends Fragment {

    private FragmentSettingsBinding binding;
    private TripViewModel tripViewModel;
    private ExploreViewModel exploreViewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tripViewModel = new ViewModelProvider(requireActivity()).get(TripViewModel.class);
        exploreViewModel = new ViewModelProvider(requireActivity()).get(ExploreViewModel.class);

        setupDarkModeToggle();
        setupCitySync();
    }

    private void setupDarkModeToggle() {
        boolean isDark = tripViewModel.isDarkModeEnabled();
        binding.switchDarkMode.setChecked(isDark);

        binding.switchDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
            tripViewModel.setDarkModeEnabled(isChecked);
            AppCompatDelegate.setDefaultNightMode(
                    isChecked ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO
            );
        });
    }

    private void setupCitySync() {
        exploreViewModel.getCityCount().observe(getViewLifecycleOwner(), count -> {
            if (binding != null) {
                int safeCount = count != null ? count : 0;
                binding.tvCachedCitiesCount.setText("Yerel veritabanında kayıtlı il sayısı: " + safeCount);
            }
        });

        exploreViewModel.getSyncState().observe(getViewLifecycleOwner(), state -> {
            if (binding == null || state == null) {
                return;
            }
            if (state.status == TripRepository.SyncState.Status.LOADING) {
                binding.progressSettingsSync.setVisibility(View.VISIBLE);
                binding.btnResyncCities.setEnabled(false);
                binding.tvSyncStatusMessage.setVisibility(View.VISIBLE);
                binding.tvSyncStatusMessage.setTextColor(
                        ContextCompat.getColor(requireContext(), R.color.tm_on_surface_variant)
                );
                binding.tvSyncStatusMessage.setText(state.message);
            } else if (state.status == TripRepository.SyncState.Status.SUCCESS) {
                binding.progressSettingsSync.setVisibility(View.GONE);
                binding.btnResyncCities.setEnabled(true);
                binding.tvSyncStatusMessage.setVisibility(View.VISIBLE);
                binding.tvSyncStatusMessage.setTextColor(
                        ContextCompat.getColor(requireContext(), R.color.tm_success)
                );
                binding.tvSyncStatusMessage.setText(state.message);
            } else if (state.status == TripRepository.SyncState.Status.ERROR) {
                binding.progressSettingsSync.setVisibility(View.GONE);
                binding.btnResyncCities.setEnabled(true);
                binding.tvSyncStatusMessage.setVisibility(View.VISIBLE);
                binding.tvSyncStatusMessage.setTextColor(
                        ContextCompat.getColor(requireContext(), R.color.tm_error)
                );
                binding.tvSyncStatusMessage.setText(state.message);
            } else {
                binding.progressSettingsSync.setVisibility(View.GONE);
                binding.btnResyncCities.setEnabled(true);
            }
        });

        binding.btnResyncCities.setOnClickListener(v -> exploreViewModel.forceSyncCities());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
