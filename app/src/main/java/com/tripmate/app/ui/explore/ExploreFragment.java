package com.tripmate.app.ui.explore;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.chip.Chip;
import com.tripmate.app.R;
import com.tripmate.app.data.local.entity.City;
import com.tripmate.app.data.repository.TripRepository;
import com.tripmate.app.databinding.FragmentExploreBinding;
import com.tripmate.app.ui.MainActivity;
import com.tripmate.app.viewmodel.ExploreViewModel;

/**
 * Keşfet Ekranı: 7 coğrafi bölge + Favoriler ChipGroup filtresi, arama çubuğu ve 81 il listesi.
 */
public class ExploreFragment extends Fragment {

    private FragmentExploreBinding binding;
    private ExploreViewModel exploreViewModel;
    private CityAdapter cityAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentExploreBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        exploreViewModel = new ViewModelProvider(requireActivity()).get(ExploreViewModel.class);

        setupRecyclerView();
        setupSearchAndFilters();
        observeData();
    }

    private void setupRecyclerView() {
        cityAdapter = new CityAdapter(new CityAdapter.OnCityActionListener() {
            @Override
            public void onCityClicked(City city) {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).openCityDetail(city.getId());
                }
            }

            @Override
            public void onFavoriteToggled(City city) {
                exploreViewModel.toggleFavorite(city);
            }
        });

        binding.rvCities.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvCities.setAdapter(cityAdapter);
    }

    private void setupSearchAndFilters() {
        binding.etSearchCity.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                exploreViewModel.setSearchQuery(s != null ? s.toString() : "");
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        binding.chipGroupRegions.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds == null || checkedIds.isEmpty()) {
                exploreViewModel.setRegionFilter(ExploreViewModel.FILTER_ALL);
                return;
            }
            int checkedId = checkedIds.get(0);
            Chip selectedChip = group.findViewById(checkedId);
            if (selectedChip != null) {
                exploreViewModel.setRegionFilter(selectedChip.getText().toString());
            }
        });

        binding.btnExploreRetry.setOnClickListener(v -> exploreViewModel.forceSyncCities());

        restoreSelectedChip(exploreViewModel.getSelectedFilterValue());
    }

    private void restoreSelectedChip(String filter) {
        int chipId = R.id.chipAll;
        if (ExploreViewModel.FILTER_FAVORITES.equals(filter)) {
            chipId = R.id.chipFavorites;
        } else if ("Marmara".equals(filter)) {
            chipId = R.id.chipMarmara;
        } else if ("Ege".equals(filter)) {
            chipId = R.id.chipEge;
        } else if ("Akdeniz".equals(filter)) {
            chipId = R.id.chipAkdeniz;
        } else if ("İç Anadolu".equals(filter)) {
            chipId = R.id.chipIcAnadolu;
        } else if ("Karadeniz".equals(filter)) {
            chipId = R.id.chipKaradeniz;
        } else if ("Doğu Anadolu".equals(filter)) {
            chipId = R.id.chipDoguAnadolu;
        } else if ("Güneydoğu Anadolu".equals(filter)) {
            chipId = R.id.chipGuneydogu;
        }
        binding.chipGroupRegions.check(chipId);
    }

    private void observeData() {
        exploreViewModel.getFilteredCities().observe(getViewLifecycleOwner(), cities -> {
            cityAdapter.submitList(cities);
            int count = cities != null ? cities.size() : 0;
            binding.tvCityResultCount.setText(count + " il listeleniyor");
            binding.tvExploreEmpty.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
        });

        exploreViewModel.getSyncState().observe(getViewLifecycleOwner(), state -> {
            if (state == null) {
                return;
            }
            binding.layoutExploreLoading.setVisibility(
                    state.status == TripRepository.SyncState.Status.LOADING ? View.VISIBLE : View.GONE
            );
            if (state.status == TripRepository.SyncState.Status.ERROR) {
                binding.layoutExploreError.setVisibility(View.VISIBLE);
                binding.tvExploreError.setText(state.message);
            } else {
                binding.layoutExploreError.setVisibility(View.GONE);
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
