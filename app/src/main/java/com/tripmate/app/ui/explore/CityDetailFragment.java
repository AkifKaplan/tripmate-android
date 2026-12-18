package com.tripmate.app.ui.explore;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.tripmate.app.R;
import com.tripmate.app.data.local.entity.City;
import com.tripmate.app.data.remote.model.CityDto;
import com.tripmate.app.data.repository.TripRepository;
import com.tripmate.app.databinding.FragmentCityDetailBinding;
import com.tripmate.app.ui.MainActivity;
import com.tripmate.app.ui.detail.TripDetailFragment;
import com.tripmate.app.utils.AssetJsonHelper;
import com.tripmate.app.viewmodel.ExploreViewModel;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Şehir Detay Ekranı: Şehir bilgileri, popüler mekanlar ve otomatik bütçe hesaplı "Seyahat Planla" formu.
 */
public class CityDetailFragment extends Fragment {

    private static final String ARG_CITY_ID = "arg_city_id";
    private static final Locale TR_LOCALE = new Locale("tr", "TR");

    private static final String[] TRANSPORT_TYPES = {"Uçak", "Otobüs", "Tren", "Özel Araç"};
    private static final double[] DEFAULT_TRANSPORT_COSTS = {2500.0, 900.0, 750.0, 1800.0};

    private FragmentCityDetailBinding binding;
    private ExploreViewModel exploreViewModel;

    private int cityId;
    private City currentCity;
    private long startDateMillis;
    private long endDateMillis;

    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy", TR_LOCALE);
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(TR_LOCALE);

    public static CityDetailFragment newInstance(int cityId) {
        CityDetailFragment fragment = new CityDetailFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_CITY_ID, cityId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            cityId = getArguments().getInt(ARG_CITY_ID, 34);
        }
        currencyFormat.setMaximumFractionDigits(0);

        // Varsayılan tarih aralığı: 3 gün sonra başlangıç, 6 gün sonra bitiş (3 gün)
        Calendar startCal = Calendar.getInstance();
        startCal.add(Calendar.DAY_OF_YEAR, 3);
        startDateMillis = TripRepository.toStartOfDayMillis(startCal.getTimeInMillis());

        Calendar endCal = Calendar.getInstance();
        endCal.add(Calendar.DAY_OF_YEAR, 6);
        endDateMillis = TripRepository.toStartOfDayMillis(endCal.getTimeInMillis());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentCityDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        exploreViewModel = new ViewModelProvider(requireActivity()).get(ExploreViewModel.class);

        binding.toolbarCityDetail.setNavigationOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack()
        );

        setupPlannerControls();
        observeCity();
    }

    private void setupPlannerControls() {
        updateDateButtons();

        binding.btnSelectStartDate.setOnClickListener(v -> showDatePicker(true));
        binding.btnSelectEndDate.setOnClickListener(v -> showDatePicker(false));

        ArrayAdapter<String> transportAdapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                TRANSPORT_TYPES
        );
        transportAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerTransportType.setAdapter(transportAdapter);

        binding.spinnerTransportType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position >= 0 && position < DEFAULT_TRANSPORT_COSTS.length) {
                    binding.etTransportCost.setText(String.valueOf((int) DEFAULT_TRANSPORT_COSTS[position]));
                    updateBudgetPreview();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        binding.etTransportCost.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateBudgetPreview();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        binding.btnDetailFavorite.setOnClickListener(v -> {
            if (currentCity != null) {
                exploreViewModel.toggleFavorite(currentCity);
            }
        });

        binding.btnCreateTrip.setOnClickListener(v -> createTrip());
    }

    private void observeCity() {
        exploreViewModel.getCityById(cityId).observe(getViewLifecycleOwner(), city -> {
            if (city == null || binding == null) {
                return;
            }
            currentCity = city;
            binding.toolbarCityDetail.setTitle(city.getName());
            binding.tvDetailCityName.setText(city.getName());
            binding.tvDetailMeta.setText(city.getRegion() + " Bölgesi • " + city.getCategory());
            binding.tvAvgHotelCost.setText(currencyFormat.format(city.getAvgHotelCost()) + " TL");
            binding.tvAvgFoodCost.setText(currencyFormat.format(city.getAvgFoodCost()) + " TL");

            Glide.with(this)
                    .load(city.getImageUrl())
                    .placeholder(R.drawable.bg_city_placeholder)
                    .error(R.drawable.bg_city_placeholder)
                    .centerCrop()
                    .into(binding.ivCityHero);

            if (city.isFavorite()) {
                binding.btnDetailFavorite.setImageResource(R.drawable.ic_favorite_filled);
                binding.btnDetailFavorite.setColorFilter(
                        ContextCompat.getColor(requireContext(), R.color.tm_favorite_active)
                );
            } else {
                binding.btnDetailFavorite.setImageResource(R.drawable.ic_favorite_border);
                binding.btnDetailFavorite.setColorFilter(
                        ContextCompat.getColor(requireContext(), R.color.tm_favorite_inactive)
                );
            }

            List<CityDto.PopularPlaceDto> places = AssetJsonHelper.parsePopularPlaces(city.getPopularPlacesJson());
            if (places.isEmpty()) {
                binding.tvPopularPlacesList.setText("Popüler mekan bilgisi bulunmuyor.");
            } else {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < places.size(); i++) {
                    sb.append("• ").append(places.get(i).getName());
                    if (i < places.size() - 1) {
                        sb.append("\n");
                    }
                }
                binding.tvPopularPlacesList.setText(sb.toString());
            }

            updateBudgetPreview();
        });
    }

    private void showDatePicker(boolean isStart) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(isStart ? startDateMillis : endDateMillis);

        DatePickerDialog dialog = new DatePickerDialog(
                requireContext(),
                (view, year, month, dayOfMonth) -> {
                    Calendar selected = Calendar.getInstance();
                    selected.set(year, month, dayOfMonth, 0, 0, 0);
                    selected.set(Calendar.MILLISECOND, 0);
                    long millis = selected.getTimeInMillis();

                    if (isStart) {
                        startDateMillis = millis;
                        if (endDateMillis < startDateMillis) {
                            endDateMillis = startDateMillis + 86_400_000L;
                        }
                    } else {
                        if (millis < startDateMillis) {
                            Toast.makeText(requireContext(), "Bitiş tarihi başlangıçtan önce olamaz.", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        endDateMillis = millis;
                    }
                    updateDateButtons();
                    updateBudgetPreview();
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
        );
        dialog.show();
    }

    private void updateDateButtons() {
        binding.btnSelectStartDate.setText("Gidiş: " + dateFormat.format(new Date(startDateMillis)));
        binding.btnSelectEndDate.setText("Dönüş: " + dateFormat.format(new Date(endDateMillis)));
    }

    private double parseTransportCost() {
        String text = binding.etTransportCost.getText() != null
                ? binding.etTransportCost.getText().toString().trim()
                : "";
        if (text.isEmpty()) {
            return 0.0;
        }
        try {
            return Math.max(0.0, Double.parseDouble(text));
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    private void updateBudgetPreview() {
        if (currentCity == null || binding == null) {
            return;
        }
        long days = TripRepository.calculateTripDays(startDateMillis, endDateMillis);
        double transportCost = parseTransportCost();
        double totalBudget = TripRepository.calculateEstimatedBudget(
                currentCity, startDateMillis, endDateMillis, transportCost
        );
        String summary = String.format(
                TR_LOCALE,
                "Süre: %d gün\nTahmini Toplam Bütçe: %s TL\n(%d gün × %s TL konaklama/yemek + %s TL ulaşım)",
                days,
                currencyFormat.format(totalBudget),
                days,
                currencyFormat.format(currentCity.getAvgHotelCost() + currentCity.getAvgFoodCost()),
                currencyFormat.format(transportCost)
        );
        binding.tvBudgetPreview.setText(summary);
    }

    private void createTrip() {
        if (currentCity == null) {
            return;
        }
        binding.btnCreateTrip.setEnabled(false);
        double transportCost = parseTransportCost();
        String transportType = binding.spinnerTransportType.getSelectedItem() != null
                ? binding.spinnerTransportType.getSelectedItem().toString()
                : "Ulaşım";

        exploreViewModel.createTripFromCity(
                currentCity,
                startDateMillis,
                endDateMillis,
                transportCost,
                transportType,
                tripId -> {
                    if (!isAdded()) {
                        return;
                    }
                    Toast.makeText(
                            requireContext(),
                            currentCity.getName() + " seyahati oluşturuldu!",
                            Toast.LENGTH_SHORT
                    ).show();
                    if (getActivity() instanceof MainActivity) {
                        requireActivity().getSupportFragmentManager().popBackStack();
                        ((MainActivity) getActivity()).openTripDetail(tripId, TripDetailFragment.TAB_PLAN);
                    }
                }
        );
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
