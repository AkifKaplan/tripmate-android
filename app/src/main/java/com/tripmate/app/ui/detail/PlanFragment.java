package com.tripmate.app.ui.detail;

import android.graphics.Paint;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.tripmate.app.R;
import com.tripmate.app.data.local.entity.Trip;
import com.tripmate.app.data.local.entity.TripPlace;
import com.tripmate.app.databinding.DialogAddPlaceBinding;
import com.tripmate.app.databinding.FragmentPlanBinding;
import com.tripmate.app.databinding.ItemTripPlaceBinding;
import com.tripmate.app.utils.MoovitHelper;
import com.tripmate.app.utils.ShareHelper;
import com.tripmate.app.viewmodel.TripViewModel;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Seyahat Planı Alt Modülü: Popüler ve kullanıcı ekli mekanlar (CheckBox + ProgressBar),
 * not ekleme, Moovit toplu taşıma yönlendirmesi, Planı Paylaş ve '+ Yer Ekle' dialogu.
 */
public class PlanFragment extends Fragment {

    private static final String ARG_TRIP_ID = "arg_trip_id";

    private FragmentPlanBinding binding;
    private TripViewModel tripViewModel;
    private PlaceAdapter placeAdapter;

    private long tripId;
    private Trip currentTrip;
    private List<TripPlace> currentPlaces = new ArrayList<>();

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
                tripViewModel.deleteTripPlace(place);
            }
        });

        binding.rvPlanPlaces.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvPlanPlaces.setAdapter(placeAdapter);
    }

    private void setupButtons() {
        binding.btnSharePlan.setOnClickListener(v -> {
            if (currentTrip == null) {
                Toast.makeText(requireContext(), "Seyahat bilgisi yükleniyor...", Toast.LENGTH_SHORT).show();
                return;
            }
            ShareHelper.shareTripPlan(requireContext(), currentTrip, currentPlaces);
        });

        binding.btnAddPlace.setOnClickListener(v -> showAddPlaceDialog());
    }

    private void observeData() {
        tripViewModel.getTripById(tripId).observe(getViewLifecycleOwner(), trip -> currentTrip = trip);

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

    private void showAddPlaceDialog() {
        DialogAddPlaceBinding dialogBinding = DialogAddPlaceBinding.inflate(getLayoutInflater());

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
                    double lat = currentTrip != null ? currentTrip.getLat() : 0.0;
                    double lon = currentTrip != null ? currentTrip.getLon() : 0.0;

                    TripPlace newPlace = new TripPlace(tripId, name, "", lat, lon, false, note);
                    tripViewModel.addTripPlace(newPlace);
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
                        && Objects.equals(oldItem.getName(), newItem.getName())
                        && Objects.equals(oldItem.getNote(), newItem.getNote())
                        && Objects.equals(oldItem.getImageUrl(), newItem.getImageUrl());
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

                Glide.with(itemBinding.ivPlaceThumb.getContext())
                        .load(place.getImageUrl())
                        .placeholder(R.drawable.bg_city_placeholder)
                        .error(R.drawable.bg_city_placeholder)
                        .centerCrop()
                        .into(itemBinding.ivPlaceThumb);

                itemBinding.cbPlaceVisited.setOnCheckedChangeListener(null);
                itemBinding.cbPlaceVisited.setChecked(place.isVisited());
                itemBinding.cbPlaceVisited.setOnCheckedChangeListener((buttonView, isChecked) -> {
                    if (listener != null) {
                        listener.onVisitedToggled(place, isChecked);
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
