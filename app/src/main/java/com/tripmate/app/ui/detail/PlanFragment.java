package com.tripmate.app.ui.detail;

import android.graphics.Paint;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.tripmate.app.data.local.AppDatabase;
import com.tripmate.app.data.local.entity.Expense;
import com.tripmate.app.data.local.entity.PackingItem;
import com.tripmate.app.data.local.entity.Trip;
import com.tripmate.app.data.local.entity.TripPlace;
import com.tripmate.app.data.local.entity.TripStop;
import com.tripmate.app.data.repository.TripRepository;
import com.tripmate.app.databinding.DialogAddPlaceBinding;
import com.tripmate.app.databinding.FragmentPlanBinding;
import com.tripmate.app.databinding.ItemTripPlaceBinding;
import com.tripmate.app.utils.CityTravelGuideHelper;
import com.tripmate.app.utils.MemoryPhotoHelper;
import com.tripmate.app.utils.MoovitHelper;
import com.tripmate.app.utils.PdfExportHelper;
import com.tripmate.app.utils.PlacePhotos;
import com.tripmate.app.utils.ShareHelper;
import com.tripmate.app.viewmodel.TripViewModel;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Seyahat Planı Alt Modülü: Gün bazlı gezi programı (Gün/Zaman Dilimi),
 * akıllı rota optimizasyonu, kişisel anı fotoğrafları, Moovit yol tarifi,
 * metin paylaşımı ve tek tıkla PDF dışa aktarma.
 */
public class PlanFragment extends Fragment {

    private static final String ARG_TRIP_ID = "arg_trip_id";
    private static final String[] TIME_SLOTS = {"Sabah", "Öğle", "Akşam", "Esnek"};

    private FragmentPlanBinding binding;
    private TripViewModel tripViewModel;
    private PlaceAdapter placeAdapter;

    private long tripId;
    private Trip currentTrip;
    private List<TripPlace> currentPlaces = new ArrayList<>();
    private List<Expense> currentExpenses = new ArrayList<>();
    private List<PackingItem> currentPackingItems = new ArrayList<>();

    private TripPlace pendingPhotoPlace;

    private final ActivityResultLauncher<String> memoryPhotoPicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::handleMemoryPhotoPicked);

    public static PlanFragment newInstance(long tripId) {
        PlanFragment fragment = new PlanFragment();
        Bundle args = new Bundle();
        args.putLong(ARG_TRIP_ID, tripId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            tripId = getArguments().getLong(ARG_TRIP_ID, -1L);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentPlanBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tripViewModel = new ViewModelProvider(requireActivity()).get(TripViewModel.class);

        setupRecyclerView();
        setupButtons();
        observeData();
    }

    private void setupRecyclerView() {
        placeAdapter = new PlaceAdapter(new PlaceAdapter.OnPlaceActionListener() {
            @Override
            public void onVisitedToggled(TripPlace place, boolean isVisited) {
                tripViewModel.updatePlaceVisited(place.getId(), isVisited);
            }

            @Override
            public void onEditScheduleClicked(TripPlace place) {
                showEditScheduleDialog(place);
            }

            @Override
            public void onAddMemoryPhotoClicked(TripPlace place) {
                pendingPhotoPlace = place;
                memoryPhotoPicker.launch("image/*");
            }

            @Override
            public void onEditNoteClicked(TripPlace place) {
                showEditNoteDialog(place);
            }

            @Override
            public void onMoovitClicked(TripPlace place) {
                double lat = place.getLat();
                double lon = place.getLon();
                if (lat == 0.0 && lon == 0.0 && currentTrip != null) {
                    lat = currentTrip.getLat();
                    lon = currentTrip.getLon();
                }
                MoovitHelper.openDirections(requireContext(), lat, lon, place.getName());
            }

            @Override
            public void onDeleteClicked(TripPlace place) {
                MemoryPhotoHelper.deletePhotoIfExists(place.getMemoryPhotoPath());
                tripViewModel.deleteTripPlace(place);
            }
        });

        binding.rvPlanPlaces.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvPlanPlaces.setAdapter(placeAdapter);
    }

    private void setupButtons() {
        binding.btnOptimizeRoute.setOnClickListener(v -> {
            if (currentTrip == null || currentPlaces.size() < 2) {
                Toast.makeText(requireContext(), "Rota optimizasyonu için en az 2 mekan gerekir.", Toast.LENGTH_SHORT).show();
                return;
            }
            tripViewModel.optimizeTripRoute(tripId, currentTrip.getLat(), currentTrip.getLon(), (count, totalKm) -> {
                if (!isAdded()) return;
                String msg = String.format(
                        Locale.getDefault(),
                        "%d mekan gün bazlı en yakın rota sırasına dizildi (~%.1f km).",
                        count, totalKm
                );
                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
            });
        });

        binding.btnSharePlan.setOnClickListener(v -> {
            if (currentTrip == null) {
                Toast.makeText(requireContext(), "Seyahat bilgisi yükleniyor...", Toast.LENGTH_SHORT).show();
                return;
            }
            ShareHelper.shareTripPlan(requireContext(), currentTrip, currentPlaces);
        });

        binding.btnExportPdf.setOnClickListener(v -> {
            if (currentTrip == null) {
                Toast.makeText(requireContext(), "Seyahat bilgisi yükleniyor...", Toast.LENGTH_SHORT).show();
                return;
            }
            PdfExportHelper.exportAndShareTripPdf(
                    requireContext(), currentTrip, currentPlaces, currentExpenses, currentPackingItems
            );
        });

        binding.btnAddPlace.setOnClickListener(v -> showAddPlaceDialog());
    }

    private void observeData() {
        tripViewModel.getTripById(tripId).observe(getViewLifecycleOwner(), trip -> {
            currentTrip = trip;
            if (binding != null && trip != null) {
                CityTravelGuideHelper.TransitGuide guide = CityTravelGuideHelper.getGuideForCity(trip.getCityName());
                binding.tvPlanTransitGuide.setText(
                        "Ulaşım Kartı: " + guide.cardName + " • " + guide.emergencyInfo
                );
            }
        });

        tripViewModel.getStopsByTripId(tripId).observe(getViewLifecycleOwner(), stops -> {
            if (binding == null) {
                return;
            }
            if (stops != null && stops.size() > 1) {
                StringBuilder sb = new StringBuilder("Tur Güzergahı: ");
                for (int i = 0; i < stops.size(); i++) {
                    TripStop s = stops.get(i);
                    if (i > 0) sb.append(" → ");
                    sb.append(s.getCityName()).append(" (").append(s.getNights()).append("g");
                    if (s.getDistanceFromPrevKm() > 0) {
                        sb.append(", ").append(s.getDistanceFromPrevKm()).append("km");
                    }
                    sb.append(")");
                }
                binding.tvTourStopsBanner.setText(sb.toString());
                binding.tvTourStopsBanner.setVisibility(View.VISIBLE);
            } else {
                binding.tvTourStopsBanner.setVisibility(View.GONE);
            }
        });

        tripViewModel.getExpensesByTripId(tripId).observe(getViewLifecycleOwner(), expenses ->
                currentExpenses = expenses != null ? expenses : new ArrayList<>()
        );

        tripViewModel.getPackingItemsByTripId(tripId).observe(getViewLifecycleOwner(), items ->
                currentPackingItems = items != null ? items : new ArrayList<>()
        );

        tripViewModel.getPlacesByTripId(tripId).observe(getViewLifecycleOwner(), places -> {
            if (binding == null) {
                return;
            }
            currentPlaces = places != null ? places : new ArrayList<>();
            placeAdapter.submitList(currentPlaces);

            int total = currentPlaces.size();
            int visited = 0;
            for (TripPlace p : currentPlaces) {
                if (p.isVisited()) {
                    visited++;
                }
            }
            int percent = total > 0 ? Math.round((visited * 100f) / total) : 0;

            binding.tvPlanProgressLabel.setText("Gezilen Yerler: " + visited + " / " + total);
            binding.tvPlanProgressPercent.setText("%" + percent);
            binding.progressPlanPlaces.setProgress(percent);
            binding.tvPlanEmpty.setVisibility(total == 0 ? View.VISIBLE : View.GONE);
        });
    }

    private void handleMemoryPhotoPicked(@Nullable Uri uri) {
        if (uri == null || pendingPhotoPlace == null || !isAdded()) {
            return;
        }
        final TripPlace targetPlace = pendingPhotoPlace;
        final String oldPath = targetPlace.getMemoryPhotoPath();
        final android.content.Context appCtx = requireContext().getApplicationContext();

        AppDatabase.DATABASE_EXECUTOR.execute(() -> {
            try {
                String savedPath = MemoryPhotoHelper.saveMemoryPhoto(appCtx, targetPlace.getId(), uri);
                if (!savedPath.isEmpty()) {
                    MemoryPhotoHelper.deletePhotoIfExists(oldPath);
                    tripViewModel.updatePlaceMemoryPhoto(targetPlace.getId(), savedPath);
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() ->
                                Toast.makeText(requireContext(), "Anı fotoğrafı kaydedildi!", Toast.LENGTH_SHORT).show()
                        );
                    }
                }
            } catch (Exception e) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() ->
                            Toast.makeText(requireContext(), "Fotoğraf kaydedilemedi.", Toast.LENGTH_SHORT).show()
                    );
                }
            }
        });
    }

    private List<String> buildDayLabels() {
        int maxDays = 1;
        if (currentTrip != null) {
            maxDays = (int) Math.max(1L, TripRepository.calculateTripDays(
                    currentTrip.getStartDateMillis(), currentTrip.getEndDateMillis()
            ));
        }
        maxDays = Math.min(30, Math.max(maxDays, 3));
        List<String> labels = new ArrayList<>();
        for (int i = 1; i <= maxDays; i++) {
            labels.add(i + ". Gün");
        }
        return labels;
    }

    private void showAddPlaceDialog() {
        DialogAddPlaceBinding dialogBinding = DialogAddPlaceBinding.inflate(getLayoutInflater());

        ArrayAdapter<String> dayAdapter = new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_spinner_item, buildDayLabels()
        );
        dayAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        dialogBinding.spinnerPlaceDay.setAdapter(dayAdapter);

        ArrayAdapter<String> slotAdapter = new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_spinner_item, TIME_SLOTS
        );
        slotAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        dialogBinding.spinnerPlaceTimeSlot.setAdapter(slotAdapter);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Gezilecek Yer Ekle")
                .setView(dialogBinding.getRoot())
                .setNegativeButton("İptal", null)
                .setPositiveButton("Ekle", (dialog, which) -> {
                    String name = dialogBinding.etPlaceName.getText() != null
                            ? dialogBinding.etPlaceName.getText().toString().trim()
                            : "";
                    String note = dialogBinding.etPlaceNote.getText() != null
                            ? dialogBinding.etPlaceNote.getText().toString().trim()
                            : "";
                    if (name.isEmpty()) {
                        Toast.makeText(requireContext(), "Lütfen mekan adını girin.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    int dayNum = dialogBinding.spinnerPlaceDay.getSelectedItemPosition() + 1;
                    String slot = dialogBinding.spinnerPlaceTimeSlot.getSelectedItem() != null
                            ? dialogBinding.spinnerPlaceTimeSlot.getSelectedItem().toString()
                            : "Sabah";
                    double lat = currentTrip != null ? currentTrip.getLat() : 0.0;
                    double lon = currentTrip != null ? currentTrip.getLon() : 0.0;

                    TripPlace newPlace = new TripPlace(
                            tripId, name, "", lat, lon, false, note,
                            dayNum, slot, currentPlaces.size(), ""
                    );
                    tripViewModel.addTripPlace(newPlace);
                })
                .show();
    }

    private void showEditScheduleDialog(TripPlace place) {
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        LinearLayout container = new LinearLayout(requireContext());
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(pad, pad, pad, pad);

        TextView lblDay = new TextView(requireContext());
        lblDay.setText("Gün Seçimi");
        container.addView(lblDay);

        Spinner spDay = new Spinner(requireContext());
        List<String> days = buildDayLabels();
        ArrayAdapter<String> dayAdapter = new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_spinner_item, days
        );
        dayAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spDay.setAdapter(dayAdapter);
        spDay.setSelection(Math.min(days.size() - 1, Math.max(0, place.getDayNumber() - 1)));
        container.addView(spDay);

        TextView lblSlot = new TextView(requireContext());
        lblSlot.setText("Zaman Dilimi");
        lblSlot.setPadding(0, pad / 2, 0, 0);
        container.addView(lblSlot);

        Spinner spSlot = new Spinner(requireContext());
        ArrayAdapter<String> slotAdapter = new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_spinner_item, TIME_SLOTS
        );
        slotAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spSlot.setAdapter(slotAdapter);
        for (int i = 0; i < TIME_SLOTS.length; i++) {
            if (TIME_SLOTS[i].equals(place.getTimeSlot())) {
                spSlot.setSelection(i);
                break;
            }
        }
        container.addView(spSlot);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(place.getName() + " – Gün & Zaman")
                .setView(container)
                .setNegativeButton("İptal", null)
                .setPositiveButton("Kaydet", (dialog, which) -> {
                    int newDay = spDay.getSelectedItemPosition() + 1;
                    String newSlot = spSlot.getSelectedItem() != null
                            ? spSlot.getSelectedItem().toString()
                            : "Sabah";
                    tripViewModel.updatePlaceSchedule(place.getId(), newDay, newSlot);
                })
                .show();
    }

    private void showEditNoteDialog(TripPlace place) {
        final EditText input = new EditText(requireContext());
        input.setHint("Bu mekan hakkında notunuz...");
        input.setText(place.getNote() != null ? place.getNote() : "");
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        input.setPadding(pad, pad, pad, pad);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(place.getName() + " – Not")
                .setView(input)
                .setNegativeButton("İptal", null)
                .setPositiveButton("Kaydet", (dialog, which) -> {
                    String note = input.getText() != null ? input.getText().toString().trim() : "";
                    tripViewModel.updatePlaceNote(place.getId(), note);
                })
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private static class PlaceAdapter extends ListAdapter<TripPlace, PlaceAdapter.PlaceViewHolder> {

        interface OnPlaceActionListener {
            void onVisitedToggled(TripPlace place, boolean isVisited);
            void onEditScheduleClicked(TripPlace place);
            void onAddMemoryPhotoClicked(TripPlace place);
            void onEditNoteClicked(TripPlace place);
            void onMoovitClicked(TripPlace place);
            void onDeleteClicked(TripPlace place);
        }

        private final OnPlaceActionListener listener;

        PlaceAdapter(OnPlaceActionListener listener) {
            super(DIFF_CALLBACK);
            this.listener = listener;
        }

        private static final DiffUtil.ItemCallback<TripPlace> DIFF_CALLBACK = new DiffUtil.ItemCallback<TripPlace>() {
            @Override
            public boolean areItemsTheSame(@NonNull TripPlace oldItem, @NonNull TripPlace newItem) {
                return oldItem.getId() == newItem.getId();
            }

            @Override
            public boolean areContentsTheSame(@NonNull TripPlace oldItem, @NonNull TripPlace newItem) {
                return oldItem.isVisited() == newItem.isVisited()
                        && oldItem.getDayNumber() == newItem.getDayNumber()
                        && oldItem.getSortOrder() == newItem.getSortOrder()
                        && Objects.equals(oldItem.getTimeSlot(), newItem.getTimeSlot())
                        && Objects.equals(oldItem.getName(), newItem.getName())
                        && Objects.equals(oldItem.getNote(), newItem.getNote())
                        && Objects.equals(oldItem.getImageUrl(), newItem.getImageUrl())
                        && Objects.equals(oldItem.getMemoryPhotoPath(), newItem.getMemoryPhotoPath());
            }
        };

        @NonNull
        @Override
        public PlaceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemTripPlaceBinding itemBinding = ItemTripPlaceBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false
            );
            return new PlaceViewHolder(itemBinding);
        }

        @Override
        public void onBindViewHolder(@NonNull PlaceViewHolder holder, int position) {
            holder.bind(getItem(position));
        }

        class PlaceViewHolder extends RecyclerView.ViewHolder {
            private final ItemTripPlaceBinding itemBinding;

            PlaceViewHolder(ItemTripPlaceBinding itemBinding) {
                super(itemBinding.getRoot());
                this.itemBinding = itemBinding;
            }

            void bind(TripPlace place) {
                itemBinding.tvPlaceName.setText(place.getName());
                itemBinding.tvPlaceScheduleBadge.setText(
                        place.getDayNumber() + ". Gün • " + place.getTimeSlot()
                );

                if (place.isVisited()) {
                    itemBinding.tvPlaceName.setPaintFlags(
                            itemBinding.tvPlaceName.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG
                    );
                } else {
                    itemBinding.tvPlaceName.setPaintFlags(
                            itemBinding.tvPlaceName.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG)
                    );
                }

                if (place.getNote() != null && !place.getNote().trim().isEmpty()) {
                    itemBinding.tvPlaceNote.setText("Not: " + place.getNote().trim());
                } else {
                    itemBinding.tvPlaceNote.setText("Not eklemek için not ikonuna dokun");
                }

                // Kişisel anı fotoğrafı varsa öncelikli göster, yoksa mekan fotoğrafını göster
                boolean hasMemoryPhoto = !place.getMemoryPhotoPath().isEmpty()
                        && new File(place.getMemoryPhotoPath()).exists();
                itemBinding.tvMemoryPhotoBadge.setVisibility(hasMemoryPhoto ? View.VISIBLE : View.GONE);
                String photoSource = hasMemoryPhoto
                        ? Uri.fromFile(new File(place.getMemoryPhotoPath())).toString()
                        : place.getImageUrl();

                PlacePhotos.bind(itemBinding.ivPlaceThumb, itemBinding.ivPlaceThumb,
                        place.getName(), photoSource);

                itemBinding.cbPlaceVisited.setOnCheckedChangeListener(null);
                itemBinding.cbPlaceVisited.setChecked(place.isVisited());
                itemBinding.cbPlaceVisited.setOnCheckedChangeListener((buttonView, isChecked) -> {
                    if (listener != null) {
                        listener.onVisitedToggled(place, isChecked);
                    }
                });

                View.OnClickListener scheduleClick = v -> {
                    if (listener != null) {
                        listener.onEditScheduleClicked(place);
                    }
                };
                itemBinding.tvPlaceScheduleBadge.setOnClickListener(scheduleClick);
                itemBinding.btnEditPlaceSchedule.setOnClickListener(scheduleClick);

                itemBinding.btnAddMemoryPhoto.setOnClickListener(v -> {
                    if (listener != null) {
                        listener.onAddMemoryPhotoClicked(place);
                    }
                });

                itemBinding.btnEditPlaceNote.setOnClickListener(v -> {
                    if (listener != null) {
                        listener.onEditNoteClicked(place);
                    }
                });

                itemBinding.btnMoovitDirections.setOnClickListener(v -> {
                    if (listener != null) {
                        listener.onMoovitClicked(place);
                    }
                });

                itemBinding.btnDeletePlace.setOnClickListener(v -> {
                    if (listener != null) {
                        listener.onDeleteClicked(place);
                    }
                });
            }
        }
    }
}
