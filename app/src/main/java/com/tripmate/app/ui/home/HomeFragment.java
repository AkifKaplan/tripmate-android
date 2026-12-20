package com.tripmate.app.ui.home;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.tripmate.app.data.local.entity.Trip;
import com.tripmate.app.data.local.entity.TripPlace;
import com.tripmate.app.data.local.entity.TripStop;
import com.tripmate.app.data.repository.TripRepository;
import com.tripmate.app.databinding.DialogEditTripBinding;
import com.tripmate.app.databinding.FragmentHomeBinding;
import com.tripmate.app.ui.MainActivity;
import com.tripmate.app.ui.detail.TripDetailFragment;
import com.tripmate.app.utils.TransportHelper;
import com.tripmate.app.viewmodel.TripViewModel;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Ana Ekran: En yakın aktif seyahat için Geri Sayım Kartı, varış hava durumu,
 * gezilen yer ilerleme çubuğu, kalan bütçe, hızlı erişim panelleri ve diğer/geçmiş seyahat listesi.
 */
public class HomeFragment extends Fragment {

    private static final Locale TR_LOCALE = new Locale("tr", "TR");
    private static final long MILLIS_PER_DAY = 86_400_000L;

    private FragmentHomeBinding binding;
    private TripViewModel tripViewModel;
    private TripAdapter tripAdapter;

    private Trip activeTrip;
    private List<Trip> latestTrips = new ArrayList<>();
    private List<TripStop> latestStops = new ArrayList<>();
    private long observedActiveTripId = -1L;
    private LiveData<List<TripPlace>> activePlacesLiveData;
    private LiveData<Double> activeTotalExpenseLiveData;

    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy", TR_LOCALE);
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(TR_LOCALE);

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        currencyFormat.setMaximumFractionDigits(0);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tripViewModel = new ViewModelProvider(requireActivity()).get(TripViewModel.class);

        setupRecyclerView();
        setupClickListeners();
        observeTrips();
        observeHomeWeather();
    }

    private void setupRecyclerView() {
        tripAdapter = new TripAdapter(new TripAdapter.OnTripActionListener() {
            @Override
            public void onTripClicked(Trip trip) {
                openTripDetail(trip.getId(), TripDetailFragment.TAB_PLAN);
            }

            @Override
            public void onEditTripClicked(Trip trip) {
                showEditTripDialog(trip);
            }

            @Override
            public void onDeleteTripClicked(Trip trip) {
                showDeleteConfirmation(trip);
            }
        });
        binding.rvTrips.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvTrips.setAdapter(tripAdapter);
    }

    private void setupClickListeners() {
        binding.btnGoExplore.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).switchToExploreTab();
            }
        });

        binding.cardCountdownHero.setOnClickListener(v -> {
            if (activeTrip != null) {
                openTripDetail(activeTrip.getId(), TripDetailFragment.TAB_PLAN);
            }
        });

        binding.cardQuickPlan.setOnClickListener(v -> {
            if (activeTrip != null) {
                openTripDetail(activeTrip.getId(), TripDetailFragment.TAB_PLAN);
            }
        });

        binding.cardQuickBudget.setOnClickListener(v -> {
            if (activeTrip != null) {
                openTripDetail(activeTrip.getId(), TripDetailFragment.TAB_BUDGET);
            }
        });

        binding.cardQuickPacking.setOnClickListener(v -> {
            if (activeTrip != null) {
                openTripDetail(activeTrip.getId(), TripDetailFragment.TAB_PACKING);
            }
        });

        binding.btnWeatherRetry.setOnClickListener(v -> {
            if (activeTrip != null) {
                tripViewModel.loadHomeWeatherIfNeeded(activeTrip, true);
            }
        });

        binding.btnHeroIntercityNav.setOnClickListener(v -> {
            if (activeTrip != null) {
                TransportHelper.openIntercityNavigation(
                        requireContext(),
                        activeTrip.getOriginLat(), activeTrip.getOriginLon(),
                        activeTrip.getLat(), activeTrip.getLon(),
                        activeTrip.getCityName()
                );
            }
        });

        binding.cardTurkeyMap.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openTurkeyMap();
            }
        });

        binding.cardRoadTrip.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openRoadTripPlanner();
            }
        });
    }

    private void observeTrips() {
        tripViewModel.getAllStops().observe(getViewLifecycleOwner(), stops -> {
            latestStops = stops != null ? stops : new ArrayList<>();
            updateHomeMapCard();
        });

        tripViewModel.getAllTrips().observe(getViewLifecycleOwner(), trips -> {
            if (binding == null) {
                return;
            }
            latestTrips = trips != null ? trips : new ArrayList<>();
            updateHomeMapCard();

            if (latestTrips.isEmpty()) {
                activeTrip = null;
                observedActiveTripId = -1L;
                binding.cardEmptyState.setVisibility(View.VISIBLE);
                binding.layoutActiveTripSection.setVisibility(View.GONE);
                binding.layoutTripsListSection.setVisibility(View.GONE);
                tripAdapter.submitList(new ArrayList<>());
                return;
            }

            binding.cardEmptyState.setVisibility(View.GONE);
            binding.layoutActiveTripSection.setVisibility(View.VISIBLE);
            binding.layoutTripsListSection.setVisibility(View.VISIBLE);

            long todayStart = TripRepository.toStartOfDayMillis(System.currentTimeMillis());

            // En yakın aktif/yaklaşan seyahati seç; hepsi geçmişse en son seyahati göster
            Trip nearestActive = null;
            List<Trip> upcoming = new ArrayList<>();
            List<Trip> past = new ArrayList<>();

            for (Trip t : trips) {
                long endDay = TripRepository.toStartOfDayMillis(t.getEndDateMillis());
                if (endDay >= todayStart) {
                    upcoming.add(t);
                    if (nearestActive == null) {
                        nearestActive = t;
                    }
                } else {
                    past.add(t);
                }
            }

            if (nearestActive == null) {
                nearestActive = past.get(past.size() - 1);
            }

            activeTrip = nearestActive;
            bindActiveTripHero(activeTrip);

            // Alt listede tüm planlanan & geçmiş seyahatleri düzenli şekilde göster
            List<Trip> orderedList = new ArrayList<>();
            orderedList.addAll(upcoming);
            for (int i = past.size() - 1; i >= 0; i--) {
                orderedList.add(past.get(i));
            }
            binding.tvTripsListTitle.setText(
                    orderedList.size() > 1 ? "Planlanan ve Geçmiş Seyahatler" : "Seyahat Yönetimi"
            );
            tripAdapter.submitList(orderedList);
        });
    }

    private void updateHomeMapCard() {
        if (binding == null) {
            return;
        }
        Set<String> uniqueCities = new HashSet<>();
        for (Trip t : latestTrips) {
            uniqueCities.addAll(TripRepository.extractNormalizedCityNames(t, latestStops));
        }
        int mapCount = Math.min(81, uniqueCities.size());
        int mapPercent = Math.round((mapCount * 100f) / 81f);
        binding.tvHomeMapSummary.setText("81 ilde " + mapCount + " il planlandı / gezildi (%" + mapPercent + ")");
        binding.progressHomeMap.setProgress(mapCount);
    }

    private void bindActiveTripHero(Trip trip) {
        binding.tvHeroCityName.setText(trip.getCityName());
        String dateRange = dateFormat.format(new Date(trip.getStartDateMillis()))
                + " - "
                + dateFormat.format(new Date(trip.getEndDateMillis()));
        binding.tvHeroDateRange.setText(dateRange);

        // Kalkış → Varış rota ve kişi sayısı bilgisi
        StringBuilder meta = new StringBuilder();
        if (trip.getOriginCityName() != null && !trip.getOriginCityName().isEmpty()) {
            meta.append(trip.getOriginCityName()).append(" → ").append(trip.getCityName());
        }
        if (trip.getDistanceKm() > 0) {
            if (meta.length() > 0) meta.append(" • ");
            meta.append("~").append(trip.getDistanceKm()).append(" km");
        }
        if (trip.getTransportType() != null && !trip.getTransportType().isEmpty()) {
            if (meta.length() > 0) meta.append(" • ");
            meta.append(trip.getTransportType());
        }
        if (meta.length() > 0) meta.append(" • ");
        meta.append(trip.getTravelerCount()).append(" Kişi");

        binding.layoutHeroRouteMeta.setVisibility(View.VISIBLE);
        binding.tvHeroRouteMeta.setText(meta.toString());

        long todayStart = TripRepository.toStartOfDayMillis(System.currentTimeMillis());
        long startDay = TripRepository.toStartOfDayMillis(trip.getStartDateMillis());
        long endDay = TripRepository.toStartOfDayMillis(trip.getEndDateMillis());

        if (endDay < todayStart) {
            binding.tvHeroStatusBadge.setText("SON SEYAHAT");
            binding.tvCountdownDays.setText("Tamamlandı");
        } else if (startDay <= todayStart) {
            binding.tvHeroStatusBadge.setText("AKTİF SEYAHAT");
            binding.tvCountdownDays.setText("Devam Ediyor");
        } else {
            long daysLeft = (startDay - todayStart) / MILLIS_PER_DAY;
            binding.tvHeroStatusBadge.setText("EN YAKIN SEYAHAT");
            binding.tvCountdownDays.setText(daysLeft == 0 ? "Bugün!" : daysLeft + " gün kaldı");
        }

        // Hava durumu çağrısı
        tripViewModel.loadHomeWeatherIfNeeded(trip, false);

        // Aktif seyahatin mekan ve bütçe gözlemcilerini bağla
        if (observedActiveTripId != trip.getId()) {
            if (activePlacesLiveData != null) {
                activePlacesLiveData.removeObservers(getViewLifecycleOwner());
            }
            if (activeTotalExpenseLiveData != null) {
                activeTotalExpenseLiveData.removeObservers(getViewLifecycleOwner());
            }
            observedActiveTripId = trip.getId();

            activePlacesLiveData = tripViewModel.getPlacesByTripId(trip.getId());
            activePlacesLiveData.observe(getViewLifecycleOwner(), places -> {
                if (binding == null) {
                    return;
                }
                int total = places != null ? places.size() : 0;
                int visited = 0;
                if (places != null) {
                    for (TripPlace p : places) {
                        if (p.isVisited()) {
                            visited++;
                        }
                    }
                }
                int percent = total > 0 ? Math.round((visited * 100f) / total) : 0;
                binding.tvHeroPlacesProgress.setText("Gezilen Yerler: " + visited + "/" + total);
                binding.tvHeroPlacesPercent.setText("%" + percent);
                binding.progressHeroPlaces.setProgress(percent);
            });

            activeTotalExpenseLiveData = tripViewModel.getTotalExpenseByTripId(trip.getId());
            activeTotalExpenseLiveData.observe(getViewLifecycleOwner(), totalSpent -> {
                if (binding == null || activeTrip == null) {
                    return;
                }
                double spent = totalSpent != null ? totalSpent : 0.0;
                double remaining = activeTrip.getEstimatedBudget() - spent;
                binding.tvHeroRemainingBudget.setText(
                        "Kalan Bütçe: " + currencyFormat.format(remaining)
                                + " TL / " + currencyFormat.format(activeTrip.getEstimatedBudget()) + " TL"
                );
            });
        } else {
            // Tahmini bütçe güncellenmiş olabilir
            Double spentVal = activeTotalExpenseLiveData != null ? activeTotalExpenseLiveData.getValue() : 0.0;
            double spent = spentVal != null ? spentVal : 0.0;
            double remaining = trip.getEstimatedBudget() - spent;
            binding.tvHeroRemainingBudget.setText(
                    "Kalan Bütçe: " + currencyFormat.format(remaining)
                            + " TL / " + currencyFormat.format(trip.getEstimatedBudget()) + " TL"
            );
        }
    }

    private void observeHomeWeather() {
        tripViewModel.getHomeWeather().observe(getViewLifecycleOwner(), result -> {
            if (binding == null || result == null) {
                return;
            }
            if (activeTrip != null && result.tripId != activeTrip.getId()) {
                return;
            }
            if (result.status == TripRepository.WeatherResult.Status.LOADING) {
                binding.layoutWeatherLoading.setVisibility(View.VISIBLE);
                binding.layoutWeatherContent.setVisibility(View.GONE);
                binding.layoutWeatherError.setVisibility(View.GONE);
            } else if (result.status == TripRepository.WeatherResult.Status.ERROR) {
                binding.layoutWeatherLoading.setVisibility(View.GONE);
                binding.layoutWeatherContent.setVisibility(View.GONE);
                binding.layoutWeatherError.setVisibility(View.VISIBLE);
                binding.tvWeatherErrorMsg.setText(result.errorMessage);
            } else {
                binding.layoutWeatherLoading.setVisibility(View.GONE);
                binding.layoutWeatherError.setVisibility(View.GONE);
                binding.layoutWeatherContent.setVisibility(View.VISIBLE);

                String summary;
                if (result.isCurrentWeatherOnly) {
                    summary = String.format(
                            TR_LOCALE,
                            "%s • Anlık %.0f°C (%.0f°C / %.0f°C)",
                            result.description, result.displayTemp, result.minTemp, result.maxTemp
                    );
                } else {
                    summary = String.format(
                            TR_LOCALE,
                            "%s • %.0f°C / %.0f°C",
                            result.description, result.minTemp, result.maxTemp
                    );
                }
                binding.tvWeatherSummary.setText(summary);
                binding.tvWeatherInfoNote.setText(result.infoNote);
            }
        });
    }

    private void showEditTripDialog(Trip trip) {
        DialogEditTripBinding dialogBinding = DialogEditTripBinding.inflate(getLayoutInflater());
        dialogBinding.tvEditTripCity.setText(trip.getCityName());
        dialogBinding.etEditBudget.setText(String.valueOf((long) trip.getEstimatedBudget()));

        final long[] selectedStart = {trip.getStartDateMillis()};
        final long[] selectedEnd = {trip.getEndDateMillis()};

        dialogBinding.btnEditStartDate.setText("Gidiş: " + dateFormat.format(new Date(selectedStart[0])));
        dialogBinding.btnEditEndDate.setText("Dönüş: " + dateFormat.format(new Date(selectedEnd[0])));

        dialogBinding.btnEditStartDate.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(selectedStart[0]);
            new DatePickerDialog(requireContext(), (view, year, month, day) -> {
                Calendar c = Calendar.getInstance();
                c.set(year, month, day, 0, 0, 0);
                c.set(Calendar.MILLISECOND, 0);
                selectedStart[0] = c.getTimeInMillis();
                if (selectedEnd[0] < selectedStart[0]) {
                    selectedEnd[0] = selectedStart[0] + MILLIS_PER_DAY;
                    dialogBinding.btnEditEndDate.setText("Dönüş: " + dateFormat.format(new Date(selectedEnd[0])));
                }
                dialogBinding.btnEditStartDate.setText("Gidiş: " + dateFormat.format(new Date(selectedStart[0])));
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
        });

        dialogBinding.btnEditEndDate.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(selectedEnd[0]);
            new DatePickerDialog(requireContext(), (view, year, month, day) -> {
                Calendar c = Calendar.getInstance();
                c.set(year, month, day, 0, 0, 0);
                c.set(Calendar.MILLISECOND, 0);
                if (c.getTimeInMillis() < selectedStart[0]) {
                    Toast.makeText(requireContext(), "Bitiş tarihi başlangıçtan önce olamaz.", Toast.LENGTH_SHORT).show();
                    return;
                }
                selectedEnd[0] = c.getTimeInMillis();
                dialogBinding.btnEditEndDate.setText("Dönüş: " + dateFormat.format(new Date(selectedEnd[0])));
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
        });

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Seyahati Düzenle")
                .setView(dialogBinding.getRoot())
                .setNegativeButton("İptal", null)
                .setPositiveButton("Kaydet", (d, which) -> {
                    double budget = trip.getEstimatedBudget();
                    String budgetText = dialogBinding.etEditBudget.getText() != null
                            ? dialogBinding.etEditBudget.getText().toString().trim()
                            : "";
                    if (!budgetText.isEmpty()) {
                        try {
                            budget = Math.max(0.0, Double.parseDouble(budgetText));
                        } catch (NumberFormatException ignored) {
                        }
                    }
                    Trip updated = new Trip(
                            trip.getCityName(),
                            selectedStart[0],
                            selectedEnd[0],
                            budget,
                            trip.getLat(),
                            trip.getLon(),
                            trip.getOriginCityName(),
                            trip.getOriginLat(),
                            trip.getOriginLon(),
                            trip.getTransportType(),
                            trip.getDistanceKm(),
                            trip.getTravelerCount()
                    );
                    updated.setId(trip.getId());
                    updated.setParticipantsCsv(trip.getParticipantsCsv());
                    tripViewModel.updateTrip(updated);
                    tripViewModel.loadHomeWeatherIfNeeded(updated, true);
                    Toast.makeText(requireContext(), "Seyahat güncellendi.", Toast.LENGTH_SHORT).show();
                })
                .create();
        dialog.show();
    }

    private void showDeleteConfirmation(Trip trip) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Seyahati Sil")
                .setMessage(trip.getCityName() + " seyahati ve buna bağlı tüm plan, harcama ve valiz kayıtları silinecek. Emin misiniz?")
                .setNegativeButton("İptal", null)
                .setPositiveButton("Sil", (dialog, which) -> {
                    tripViewModel.deleteTrip(trip);
                    Toast.makeText(requireContext(), trip.getCityName() + " seyahati silindi.", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void openTripDetail(long tripId, int initialTab) {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).openTripDetail(tripId, initialTab);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        observedActiveTripId = -1L;
        activePlacesLiveData = null;
        activeTotalExpenseLiveData = null;
        binding = null;
    }
}
