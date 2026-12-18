package com.tripmate.app.ui.home;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.tripmate.app.R;
import com.tripmate.app.data.local.entity.Trip;
import com.tripmate.app.data.repository.TripRepository;
import com.tripmate.app.databinding.ItemTripBinding;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Objects;

/**
 * Ana Ekranda planlanan diğer seyahatleri ve geçmiş seyahatleri düzenleme/silme aksiyonlarıyla listeler.
 */
public class TripAdapter extends ListAdapter<Trip, TripAdapter.TripViewHolder> {

    public interface OnTripActionListener {
        void onTripClicked(Trip trip);
        void onEditTripClicked(Trip trip);
        void onDeleteTripClicked(Trip trip);
    }

    private static final Locale TR_LOCALE = new Locale("tr", "TR");
    private final OnTripActionListener listener;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy", TR_LOCALE);
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(TR_LOCALE);

    public TripAdapter(OnTripActionListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
        currencyFormat.setMaximumFractionDigits(0);
    }

    private static final DiffUtil.ItemCallback<Trip> DIFF_CALLBACK = new DiffUtil.ItemCallback<Trip>() {
        @Override
        public boolean areItemsTheSame(@NonNull Trip oldItem, @NonNull Trip newItem) {
            return oldItem.getId() == newItem.getId();
        }

        @Override
        public boolean areContentsTheSame(@NonNull Trip oldItem, @NonNull Trip newItem) {
            return Objects.equals(oldItem.getCityName(), newItem.getCityName())
                    && oldItem.getStartDateMillis() == newItem.getStartDateMillis()
                    && oldItem.getEndDateMillis() == newItem.getEndDateMillis()
                    && Double.compare(oldItem.getEstimatedBudget(), newItem.getEstimatedBudget()) == 0;
        }
    };

    @NonNull
    @Override
    public TripViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemTripBinding binding = ItemTripBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false
        );
        return new TripViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull TripViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    class TripViewHolder extends RecyclerView.ViewHolder {
        private final ItemTripBinding binding;

        TripViewHolder(ItemTripBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Trip trip) {
            binding.tvTripCityName.setText(trip.getCityName());
            String dates = dateFormat.format(new Date(trip.getStartDateMillis()))
                    + " - "
                    + dateFormat.format(new Date(trip.getEndDateMillis()));
            binding.tvTripDates.setText(dates);
            binding.tvTripBudget.setText(
                    "Tahmini Bütçe: " + currencyFormat.format(trip.getEstimatedBudget()) + " TL"
            );

            long todayStart = TripRepository.toStartOfDayMillis(System.currentTimeMillis());
            long tripStart = TripRepository.toStartOfDayMillis(trip.getStartDateMillis());
            long tripEnd = TripRepository.toStartOfDayMillis(trip.getEndDateMillis());

            if (tripEnd < todayStart) {
                binding.tvTripStatusTag.setText("Geçmiş");
                binding.tvTripStatusTag.setBackgroundColor(
                        ContextCompat.getColor(binding.getRoot().getContext(), R.color.tm_surface_variant)
                );
                binding.tvTripStatusTag.setTextColor(
                        ContextCompat.getColor(binding.getRoot().getContext(), R.color.tm_on_surface_variant)
                );
            } else if (tripStart <= todayStart) {
                binding.tvTripStatusTag.setText("Devam Ediyor");
                binding.tvTripStatusTag.setBackgroundColor(
                        ContextCompat.getColor(binding.getRoot().getContext(), R.color.tm_secondary_container)
                );
                binding.tvTripStatusTag.setTextColor(
                        ContextCompat.getColor(binding.getRoot().getContext(), R.color.tm_on_secondary_container)
                );
            } else {
                binding.tvTripStatusTag.setText("Planlanan");
                binding.tvTripStatusTag.setBackgroundColor(
                        ContextCompat.getColor(binding.getRoot().getContext(), R.color.tm_primary_container)
                );
                binding.tvTripStatusTag.setTextColor(
                        ContextCompat.getColor(binding.getRoot().getContext(), R.color.tm_on_primary_container)
                );
            }

            binding.getRoot().setOnClickListener(v -> {
                if (listener != null) {
                    listener.onTripClicked(trip);
                }
            });

            binding.btnEditTrip.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onEditTripClicked(trip);
                }
            });

            binding.btnDeleteTrip.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onDeleteTripClicked(trip);
                }
            });
        }
    }
}
