package com.tripmate.app.ui.roadtrip;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.tripmate.app.data.local.entity.City;
import com.tripmate.app.data.repository.TripRepository;
import com.tripmate.app.databinding.FragmentRoadTripBinding;
import com.tripmate.app.databinding.ItemRoadTripStopBinding;
import com.tripmate.app.ui.MainActivity;
import com.tripmate.app.ui.detail.TripDetailFragment;
import com.tripmate.app.utils.TransportHelper;
import com.tripmate.app.viewmodel.TripViewModel;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Çok Duraklı Tur Planlayıcı (Road Trip): Birden fazla şehri sırayla ekleyip
 * her durak arası mesafe, gece sayısı ve toplam tur bütçesini hesaplayarak tek seyahatte birleştirir.
 */
public class RoadTripFragment extends Fragment {

    private static final Locale TR_LOCALE = new Locale("tr", "TR");
    private static final String[] TRANSPORT_TYPES = {
            TransportHelper.TYPE_CAR,
            TransportHelper.TYPE_BUS,
            TransportHelper.TYPE_TRAIN,
            TransportHelper.TYPE_FLIGHT
    };
    private static final String[] NIGHT_OPTIONS = {
            "1 gece", "2 gece", "3 gece", "4 gece", "5 gece", "6 gece", "7 gece"
    };

    private FragmentRoadTripBinding binding;
    private TripViewModel tripViewModel;
    private StopDraftAdapter stopAdapter;

    private List<City> allCities = new ArrayList<>();
    private final List<TripRepository.RoadTripStopDraft> stopDrafts = new ArrayList<>();
    private City selectedOriginCity;
    private long startDateMillis;
    private int travelerCount = 2;
    private double computedTransportCost = 0.0;
    private boolean spinnersBound = false;

    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy", TR_LOCALE);
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(TR_LOCALE);

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        currencyFormat.setMaximumFractionDigits(0);
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, 4);
        startDateMillis = TripRepository.toStartOfDayMillis(cal.getTimeInMillis());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentRoadTripBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tripViewModel = new ViewModelProvider(requireActivity()).get(TripViewModel.class);

        binding.toolbarRoadTrip.setNavigationOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack()
        );

        stopAdapter = new StopDraftAdapter(position -> {
            if (position >= 0 && position < stopDrafts.size()) {
                stopDrafts.remove(position);
                refreshSummaryAndList();
            }
        });
        binding.rvRoadStops.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvRoadStops.setAdapter(stopAdapter);

        setupControls();
        observeCities();
    }

    private void setupControls() {
        binding.btnRoadStartDate.setText("Başlangıç: " + dateFormat.format(new Date(startDateMillis)));
        binding.tvRoadTravelers.setText(travelerCount + " Kişi");

        binding.btnRoadStartDate.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(startDateMillis);
            new DatePickerDialog(requireContext(), (view, year, month, day) -> {
                Calendar c = Calendar.getInstance();
                c.set(year, month, day, 0, 0, 0);
                c.set(Calendar.MILLISECOND, 0);
                startDateMillis = c.getTimeInMillis();
                binding.btnRoadStartDate.setText("Başlangıç: " + dateFormat.format(new Date(startDateMillis)));
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
        });

        binding.btnRoadTravelerMinus.setOnClickListener(v -> {
            if (travelerCount > 1) {
                travelerCount--;
                binding.tvRoadTravelers.setText(travelerCount + " Kişi");
                refreshSummaryAndList();
            }
        });

        binding.btnRoadTravelerPlus.setOnClickListener(v -> {
            if (travelerCount < 10) {
                travelerCount++;
                binding.tvRoadTravelers.setText(travelerCount + " Kişi");
                refreshSummaryAndList();
            }
        });

        ArrayAdapter<String> transportAdapter = new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_spinner_item, TRANSPORT_TYPES
        );
        transportAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerRoadTransport.setAdapter(transportAdapter);
        binding.spinnerRoadTransport.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                refreshSummaryAndList();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        ArrayAdapter<String> nightsAdapter = new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_spinner_item, NIGHT_OPTIONS
        );
        nightsAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerAddStopNights.setAdapter(nightsAdapter);
        binding.spinnerAddStopNights.setSelection(1); // 2 gece varsayılan

        binding.btnAddRoadStop.setOnClickListener(v -> {
            if (allCities.isEmpty()) {
                return;
            }
            int cityIdx = binding.spinnerAddStopCity.getSelectedItemPosition();
            if (cityIdx < 0 || cityIdx >= allCities.size()) {
                return;
            }
            City picked = allCities.get(cityIdx);
            int nights = binding.spinnerAddStopNights.getSelectedItemPosition() + 1;
            stopDrafts.add(new TripRepository.RoadTripStopDraft(picked, nights));
            refreshSummaryAndList();
        });

        binding.btnCreateRoadTrip.setOnClickListener(v -> createTour());
    }

    private void observeCities() {
        tripViewModel.getAllCities().observe(getViewLifecycleOwner(), cities -> {
            if (binding == null || cities == null || cities.isEmpty()) {
                return;
            }
            if (spinnersBound && allCities.size() == cities.size()) {
                return;
            }
            allCities = new ArrayList<>(cities);
            List<String> names = new ArrayList<>();
            int defaultOriginId = tripViewModel.getDefaultOriginCityId();
            int originPos = 0;
            int sampleStopPos = 0;

            for (int i = 0; i < allCities.size(); i++) {
                City c = allCities.get(i);
                names.add(c.getName());
                if (c.getId() == defaultOriginId) {
                    originPos = i;
                }
                if (c.getId() == 7) { // Antalya varsayılan durak adayı
                    sampleStopPos = i;
                }
            }

            ArrayAdapter<String> originAdapter = new ArrayAdapter<>(
                    requireContext(), android.R.layout.simple_spinner_item, names
            );
            originAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            binding.spinnerRoadOrigin.setAdapter(originAdapter);
            binding.spinnerRoadOrigin.setSelection(originPos, false);
            selectedOriginCity = allCities.get(originPos);

            binding.spinnerRoadOrigin.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    if (position >= 0 && position < allCities.size()) {
                        selectedOriginCity = allCities.get(position);
                        refreshSummaryAndList();
                    }
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) {
                }
            });

            ArrayAdapter<String> stopCityAdapter = new ArrayAdapter<>(
                    requireContext(), android.R.layout.simple_spinner_item, names
            );
            stopCityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            binding.spinnerAddStopCity.setAdapter(stopCityAdapter);
            binding.spinnerAddStopCity.setSelection(sampleStopPos, false);

            spinnersBound = true;
            refreshSummaryAndList();
        });
    }

    private void refreshSummaryAndList() {
        if (binding == null) {
            return;
        }
        binding.tvRoadStopsEmpty.setVisibility(stopDrafts.isEmpty() ? View.VISIBLE : View.GONE);

        List<Integer> legKms = new ArrayList<>();
        int totalKm = 0;
        int totalNights = 0;
        double hotelAndFood = 0.0;
        int rooms = (int) Math.ceil(travelerCount / 2.0);

        double prevLat = selectedOriginCity != null
                ? selectedOriginCity.getLat()
                : (!stopDrafts.isEmpty() ? stopDrafts.get(0).city.getLat() : 0.0);
        double prevLon = selectedOriginCity != null
                ? selectedOriginCity.getLon()
                : (!stopDrafts.isEmpty() ? stopDrafts.get(0).city.getLon() : 0.0);

        for (TripRepository.RoadTripStopDraft draft : stopDrafts) {
            int legKm = TransportHelper.calculateRoadDistanceKm(
                    prevLat, prevLon, draft.city.getLat(), draft.city.getLon()
            );
            legKms.add(legKm);
            totalKm += legKm;
            totalNights += draft.nights;
            hotelAndFood += draft.nights * ((draft.city.getAvgHotelCost() * rooms)
                    + (draft.city.getAvgFoodCost() * travelerCount));
            prevLat = draft.city.getLat();
            prevLon = draft.city.getLon();
        }

        stopAdapter.submitData(stopDrafts, legKms);

        if (stopDrafts.isEmpty()) {
            computedTransportCost = 0.0;
            binding.tvRoadTripSummary.setText(
                    "Durak eklendikçe toplam km, süre ve tahmini tur bütçesi burada hesaplanır."
            );
            return;
        }

        String transport = getSelectedTransport();
        // Tur toplam güzergah + dönüş mesafesi yaklaşık 1.5x tek yön (veya doğrudan km)
        int returnKm = selectedOriginCity != null
                ? TransportHelper.calculateRoadDistanceKm(
                        prevLat, prevLon, selectedOriginCity.getLat(), selectedOriginCity.getLon())
                : 0;
        int roundTripEquivalentOneWay = (totalKm + returnKm) / 2;
        computedTransportCost = TransportHelper.estimateRoundTripCost(
                Math.max(totalKm / 2, roundTripEquivalentOneWay), transport, travelerCount
        );

        double grandTotal = hotelAndFood + computedTransportCost;
        double perPerson = grandTotal / Math.max(1, travelerCount);
        String duration = TransportHelper.estimateDurationText(totalKm, transport, false);

        String summary = String.format(
                TR_LOCALE,
                "%d Durak • %d Gece • Toplam Rota: ~%d km (%s)\nTahmini Tur Bütçesi: %s TL (Kişi başı: %s TL)\n(Konaklama/Yemek: %s TL + Ulaşım: %s TL)",
                stopDrafts.size(),
                totalNights,
                totalKm,
                duration,
                currencyFormat.format(grandTotal),
                currencyFormat.format(perPerson),
                currencyFormat.format(hotelAndFood),
                currencyFormat.format(computedTransportCost)
        );
        binding.tvRoadTripSummary.setText(summary);
    }

    private String getSelectedTransport() {
        return binding.spinnerRoadTransport.getSelectedItem() != null
                ? binding.spinnerRoadTransport.getSelectedItem().toString()
                : TransportHelper.TYPE_CAR;
    }

    private void createTour() {
        if (stopDrafts.isEmpty()) {
            Toast.makeText(requireContext(), "Lütfen en az 1 durak ekleyin.", Toast.LENGTH_SHORT).show();
            return;
        }
        binding.btnCreateRoadTrip.setEnabled(false);
        tripViewModel.createRoadTrip(
                selectedOriginCity,
                new ArrayList<>(stopDrafts),
                startDateMillis,
                getSelectedTransport(),
                travelerCount,
                computedTransportCost,
                tripId -> {
                    if (!isAdded()) return;
                    Toast.makeText(requireContext(), "Çok duraklı tur oluşturuldu!", Toast.LENGTH_SHORT).show();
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
        spinnersBound = false;
        binding = null;
    }

    private static class StopDraftAdapter extends RecyclerView.Adapter<StopDraftAdapter.StopViewHolder> {

        interface OnRemoveListener {
            void onRemove(int position);
        }

        private final OnRemoveListener listener;
        private List<TripRepository.RoadTripStopDraft> drafts = new ArrayList<>();
        private List<Integer> legKms = new ArrayList<>();

        StopDraftAdapter(OnRemoveListener listener) {
            this.listener = listener;
        }

        void submitData(List<TripRepository.RoadTripStopDraft> drafts, List<Integer> legKms) {
            this.drafts = new ArrayList<>(drafts);
            this.legKms = new ArrayList<>(legKms);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public StopViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemRoadTripStopBinding b = ItemRoadTripStopBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false
            );
            return new StopViewHolder(b);
        }

        @Override
        public void onBindViewHolder(@NonNull StopViewHolder holder, int position) {
            TripRepository.RoadTripStopDraft draft = drafts.get(position);
            int km = position < legKms.size() ? legKms.get(position) : 0;
            holder.b.tvStopOrderBadge.setText(String.valueOf(position + 1));
            holder.b.tvStopCityName.setText(draft.city.getName());
            holder.b.tvStopMeta.setText("Önceki noktadan ~" + km + " km • " + draft.nights + " gece");
            holder.b.btnRemoveStop.setOnClickListener(v -> {
                int pos = holder.getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && listener != null) {
                    listener.onRemove(pos);
                }
            });
        }

        @Override
        public int getItemCount() {
            return drafts.size();
        }

        static class StopViewHolder extends RecyclerView.ViewHolder {
            final ItemRoadTripStopBinding b;

            StopViewHolder(ItemRoadTripStopBinding b) {
                super(b.getRoot());
                this.b = b;
            }
        }
    }
}
