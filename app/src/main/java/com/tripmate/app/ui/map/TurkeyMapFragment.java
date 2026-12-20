package com.tripmate.app.ui.map;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.tripmate.app.data.local.entity.City;
import com.tripmate.app.data.local.entity.Trip;
import com.tripmate.app.data.local.entity.TripStop;
import com.tripmate.app.data.repository.TripRepository;
import com.tripmate.app.databinding.FragmentTurkeyMapBinding;
import com.tripmate.app.ui.MainActivity;
import com.tripmate.app.viewmodel.TripViewModel;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Türkiye Gezi Haritam: 81 il üzerinde gezilen ve planlanan şehirleri görselleştirir,
 * 7 coğrafi bölge bazında keşif yüzdesini hesaplar.
 */
public class TurkeyMapFragment extends Fragment {

    private static final Locale TR_LOCALE = new Locale("tr", "TR");
    private static final String[] REGIONS = {
            "Marmara", "Ege", "Akdeniz", "İç Anadolu",
            "Karadeniz", "Doğu Anadolu", "Güneydoğu Anadolu"
    };

    private FragmentTurkeyMapBinding binding;
    private TripViewModel tripViewModel;

    private List<City> cachedCities = new ArrayList<>();
    private List<Trip> cachedTrips = new ArrayList<>();
    private List<TripStop> cachedStops = new ArrayList<>();
    private Set<String> visitedSet = new HashSet<>();
    private Set<String> plannedSet = new HashSet<>();
    private City selectedCity;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTurkeyMapBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tripViewModel = new ViewModelProvider(requireActivity()).get(TripViewModel.class);

        binding.toolbarTurkeyMap.setNavigationOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack()
        );

        binding.turkeyMapView.setOnCitySelectedListener(city -> {
            selectedCity = city;
            if (binding == null) {
                return;
            }
            binding.cardSelectedMapCity.setVisibility(View.VISIBLE);
            binding.tvSelectedMapCityName.setText(city.getName());
            String key = city.getName().trim().toLowerCase(TR_LOCALE);
            String status = visitedSet.contains(key)
                    ? "Gezildi ✓"
                    : (plannedSet.contains(key) ? "Seyahat Planlandı" : "Henüz keşfedilmedi");
            binding.tvSelectedMapCityStatus.setText(
                    city.getRegion() + " • " + city.getCategory() + " • " + status
            );
        });

        binding.btnOpenSelectedCity.setOnClickListener(v -> {
            if (selectedCity != null && getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openCityDetail(selectedCity.getId());
            }
        });

        tripViewModel.getAllCities().observe(getViewLifecycleOwner(), cities -> {
            cachedCities = cities != null ? cities : new ArrayList<>();
            refreshMapAndStats();
        });

        tripViewModel.getAllTrips().observe(getViewLifecycleOwner(), trips -> {
            cachedTrips = trips != null ? trips : new ArrayList<>();
            refreshMapAndStats();
        });

        tripViewModel.getAllStops().observe(getViewLifecycleOwner(), stops -> {
            cachedStops = stops != null ? stops : new ArrayList<>();
            refreshMapAndStats();
        });
    }

    private void refreshMapAndStats() {
        if (binding == null) {
            return;
        }
        long todayStart = TripRepository.toStartOfDayMillis(System.currentTimeMillis());
        visitedSet = new HashSet<>();
        plannedSet = new HashSet<>();

        for (Trip trip : cachedTrips) {
            List<String> cityKeys = TripRepository.extractNormalizedCityNames(trip, cachedStops);
            long endDay = TripRepository.toStartOfDayMillis(trip.getEndDateMillis());
            for (String key : cityKeys) {
                if (endDay < todayStart) {
                    visitedSet.add(key);
                } else {
                    plannedSet.add(key);
                }
            }
        }

        Set<String> allReached = new HashSet<>();
        allReached.addAll(visitedSet);
        allReached.addAll(plannedSet);

        int reachedCount = Math.min(81, allReached.size());
        int percent = Math.round((reachedCount * 100f) / 81f);

        binding.tvMapHeadline.setText("Türkiye'nin %" + percent + "'ini Keşfettin");
        binding.tvMapSubtitle.setText(
                "81 ilde " + visitedSet.size() + " gezilen • " + plannedSet.size() + " planlanan (" + reachedCount + "/81)"
        );
        binding.progressTurkeyCoverage.setProgress(reachedCount);

        binding.turkeyMapView.setMapData(cachedCities, visitedSet, plannedSet);

        // 7 bölge bazında istatistik hesapla
        Map<String, int[]> regionStats = new LinkedHashMap<>();
        for (String region : REGIONS) {
            regionStats.put(region, new int[]{0, 0}); // [reached, total]
        }
        for (City c : cachedCities) {
            int[] counts = regionStats.get(c.getRegion());
            if (counts != null) {
                counts[1]++;
                String key = c.getName().trim().toLowerCase(TR_LOCALE);
                if (allReached.contains(key)) {
                    counts[0]++;
                }
            }
        }

        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, int[]> entry : regionStats.entrySet()) {
            int reached = entry.getValue()[0];
            int total = entry.getValue()[1];
            int regPct = total > 0 ? Math.round((reached * 100f) / total) : 0;
            sb.append("• ").append(entry.getKey())
                    .append(": ").append(reached).append("/").append(total)
                    .append(" il (%").append(regPct).append(")\n");
        }
        binding.tvRegionStats.setText(sb.toString().trim());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
