package com.tripmate.app.ui.settings;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.tripmate.app.R;
import com.tripmate.app.data.local.entity.City;
import com.tripmate.app.data.repository.TripRepository;
import com.tripmate.app.databinding.FragmentSettingsBinding;
import com.tripmate.app.viewmodel.ExploreViewModel;
import com.tripmate.app.viewmodel.TripViewModel;

import java.util.ArrayList;
import java.util.List;

/**
 * Ayarlar Ekranı: Karanlık/Aydınlık tema anahtarı, Varsayılan Kalkış Şehri seçimi
 * ve 81 il verisini yeniden senkronize etme seçeneği.
 */
public class SettingsFragment extends Fragment {

    private FragmentSettingsBinding binding;
    private TripViewModel tripViewModel;
    private ExploreViewModel exploreViewModel;

    private List<City> citiesCache = new ArrayList<>();
    private boolean originSpinnerBound = false;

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
        setupDefaultOriginCitySelector();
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

    private void setupDefaultOriginCitySelector() {
        exploreViewModel.getAllCities().observe(getViewLifecycleOwner(), cities -> {
            if (binding == null || cities == null || cities.isEmpty()) {
                return;
            }
            if (originSpinnerBound && citiesCache.size() == cities.size()) {
                return;
            }
            citiesCache = new ArrayList<>(cities);
            List<String> names = new ArrayList<>();
            int savedId = exploreViewModel.getDefaultOriginCityId();
            int selectedPos = 0;

            for (int i = 0; i < citiesCache.size(); i++) {
                City c = citiesCache.get(i);
                names.add(c.getName() + " (" + c.getRegion() + ")");
                if (c.getId() == savedId) {
                    selectedPos = i;
                }
            }

            ArrayAdapter<String> adapter = new ArrayAdapter<>(
                    requireContext(),
                    android.R.layout.simple_spinner_item,
                    names
            );
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            binding.spinnerDefaultOriginCity.setAdapter(adapter);
            binding.spinnerDefaultOriginCity.setSelection(selectedPos, false);
            originSpinnerBound = true;

            binding.spinnerDefaultOriginCity.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    if (position >= 0 && position < citiesCache.size()) {
                        exploreViewModel.setDefaultOriginCityId(citiesCache.get(position).getId());
                    }
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) {
                }
            });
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
        originSpinnerBound = false;
        binding = null;
    }
}
