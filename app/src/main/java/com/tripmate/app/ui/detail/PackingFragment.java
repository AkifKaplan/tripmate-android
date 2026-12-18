package com.tripmate.app.ui.detail;

import android.graphics.Paint;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.tripmate.app.data.local.entity.PackingItem;
import com.tripmate.app.data.local.entity.Trip;
import com.tripmate.app.data.repository.TripRepository;
import com.tripmate.app.databinding.DialogAddPackingBinding;
import com.tripmate.app.databinding.FragmentPackingBinding;
import com.tripmate.app.databinding.ItemPackingBinding;
import com.tripmate.app.viewmodel.TripViewModel;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Valiz & Hazırlık Alt Modülü: Standart eşyalar + Open-Meteo kaynaklı hava durumu önerileri
 * (CheckBox + ProgressBar) ve '+ Eşya Ekle' dialogu.
 */
public class PackingFragment extends Fragment {

    private static final String ARG_TRIP_ID = "arg_trip_id";
    private static final Locale TR_LOCALE = new Locale("tr", "TR");

    private FragmentPackingBinding binding;
    private TripViewModel tripViewModel;
    private PackingAdapter packingAdapter;

    private long tripId;
    private Trip currentTrip;

    public static PackingFragment newInstance(long tripId) {
        PackingFragment fragment = new PackingFragment();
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
        binding = FragmentPackingBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tripViewModel = new ViewModelProvider(requireActivity()).get(TripViewModel.class);

        packingAdapter = new PackingAdapter(new PackingAdapter.OnPackingActionListener() {
            @Override
            public void onPackedToggled(PackingItem item, boolean isPacked) {
                tripViewModel.updatePackingItemPacked(item.getId(), isPacked);
            }

            @Override
            public void onDeleteClicked(PackingItem item) {
                tripViewModel.deletePackingItem(item);
            }
        });

        binding.rvPackingItems.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvPackingItems.setAdapter(packingAdapter);

        binding.btnAddPackingItem.setOnClickListener(v -> showAddPackingDialog());
        binding.btnPackingWeatherRetry.setOnClickListener(v -> {
            if (currentTrip != null) {
                tripViewModel.loadDetailWeatherIfNeeded(currentTrip, true);
            }
        });

        observeData();
    }

    private void observeData() {
        tripViewModel.getTripById(tripId).observe(getViewLifecycleOwner(), trip -> currentTrip = trip);

        tripViewModel.getPackingItemsByTripId(tripId).observe(getViewLifecycleOwner(), items -> {
            if (binding == null) {
                return;
            }
            packingAdapter.submitList(items);

            int total = items != null ? items.size() : 0;
            int packed = 0;
            if (items != null) {
                for (PackingItem item : items) {
                    if (item.isPacked()) {
                        packed++;
                    }
                }
            }
            int percent = total > 0 ? Math.round((packed * 100f) / total) : 0;
            binding.tvPackingProgressLabel.setText("Valiz Hazırlığı: " + packed + " / " + total);
            binding.tvPackingProgressPercent.setText("%" + percent);
            binding.progressPacking.setProgress(percent);
            binding.tvPackingEmpty.setVisibility(total == 0 ? View.VISIBLE : View.GONE);
        });

        tripViewModel.getDetailWeather().observe(getViewLifecycleOwner(), result -> {
            if (binding == null || result == null || result.tripId != tripId) {
                return;
            }
            if (result.status == TripRepository.WeatherResult.Status.LOADING) {
                binding.layoutPackingWeatherLoading.setVisibility(View.VISIBLE);
                binding.layoutPackingWeatherContent.setVisibility(View.GONE);
                binding.layoutPackingWeatherError.setVisibility(View.GONE);
            } else if (result.status == TripRepository.WeatherResult.Status.ERROR) {
                binding.layoutPackingWeatherLoading.setVisibility(View.GONE);
                binding.layoutPackingWeatherContent.setVisibility(View.GONE);
                binding.layoutPackingWeatherError.setVisibility(View.VISIBLE);
                binding.tvPackingWeatherError.setText(result.errorMessage);
            } else {
                binding.layoutPackingWeatherLoading.setVisibility(View.GONE);
                binding.layoutPackingWeatherError.setVisibility(View.GONE);
                binding.layoutPackingWeatherContent.setVisibility(View.VISIBLE);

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
                binding.tvPackingWeatherSummary.setText(summary);
                binding.tvPackingWeatherNote.setText(
                        result.isFarFuture
                                ? result.infoNote
                                : (result.isPastTrip
                                ? result.infoNote
                                : "Varış hava durumuna göre önerilen eşyalar otomatik eklendi.")
                );
            }
        });
    }

    private void showAddPackingDialog() {
        DialogAddPackingBinding dialogBinding = DialogAddPackingBinding.inflate(getLayoutInflater());

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Valize Eşya Ekle")
                .setView(dialogBinding.getRoot())
                .setNegativeButton("İptal", null)
                .setPositiveButton("Ekle", (dialog, which) -> {
                    String name = dialogBinding.etPackingItemName.getText() != null
                            ? dialogBinding.etPackingItemName.getText().toString().trim()
                            : "";
                    if (name.isEmpty()) {
                        Toast.makeText(requireContext(), "Lütfen eşya adını girin.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    tripViewModel.addPackingItem(new PackingItem(tripId, name, false, false));
                })
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private static class PackingAdapter extends ListAdapter<PackingItem, PackingAdapter.PackingViewHolder> {

        interface OnPackingActionListener {
            void onPackedToggled(PackingItem item, boolean isPacked);
            void onDeleteClicked(PackingItem item);
        }

        private final OnPackingActionListener listener;

        PackingAdapter(OnPackingActionListener listener) {
            super(DIFF_CALLBACK);
            this.listener = listener;
        }

        private static final DiffUtil.ItemCallback<PackingItem> DIFF_CALLBACK = new DiffUtil.ItemCallback<PackingItem>() {
            @Override
            public boolean areItemsTheSame(@NonNull PackingItem oldItem, @NonNull PackingItem newItem) {
                return oldItem.getId() == newItem.getId();
            }

            @Override
            public boolean areContentsTheSame(@NonNull PackingItem oldItem, @NonNull PackingItem newItem) {
                return oldItem.isPacked() == newItem.isPacked()
                        && oldItem.isWeatherSuggested() == newItem.isWeatherSuggested()
                        && Objects.equals(oldItem.getItemName(), newItem.getItemName());
            }
        };

        @NonNull
        @Override
        public PackingViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemPackingBinding itemBinding = ItemPackingBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false
            );
            return new PackingViewHolder(itemBinding);
        }

        @Override
        public void onBindViewHolder(@NonNull PackingViewHolder holder, int position) {
            holder.bind(getItem(position));
        }

        class PackingViewHolder extends RecyclerView.ViewHolder {
            private final ItemPackingBinding itemBinding;

            PackingViewHolder(ItemPackingBinding itemBinding) {
                super(itemBinding.getRoot());
                this.itemBinding = itemBinding;
            }

            void bind(PackingItem item) {
                itemBinding.tvPackingItemName.setText(item.getItemName());

                if (item.isPacked()) {
                    itemBinding.tvPackingItemName.setPaintFlags(
                            itemBinding.tvPackingItemName.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG
                    );
                } else {
                    itemBinding.tvPackingItemName.setPaintFlags(
                            itemBinding.tvPackingItemName.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG)
                    );
                }

                itemBinding.tvWeatherSuggestedBadge.setVisibility(
                        item.isWeatherSuggested() ? View.VISIBLE : View.GONE
                );

                itemBinding.cbPackingItem.setOnCheckedChangeListener(null);
                itemBinding.cbPackingItem.setChecked(item.isPacked());
                itemBinding.cbPackingItem.setOnCheckedChangeListener((buttonView, isChecked) -> {
                    if (listener != null) {
                        listener.onPackedToggled(item, isChecked);
                    }
                });

                itemBinding.btnDeletePackingItem.setOnClickListener(v -> {
                    if (listener != null) {
                        listener.onDeleteClicked(item);
                    }
                });
            }
        }
    }
}
