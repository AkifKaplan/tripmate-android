package com.tripmate.app.ui.explore;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.tripmate.app.R;
import com.tripmate.app.data.local.entity.City;
import com.tripmate.app.databinding.ItemCityBinding;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.Objects;

/**
 * Keşfet ekranında 81 ili Glide görselleri ve favori kalp butonuyla listeleyen Adapter.
 */
public class CityAdapter extends ListAdapter<City, CityAdapter.CityViewHolder> {

    public interface OnCityActionListener {
        void onCityClicked(City city);
        void onFavoriteToggled(City city);
    }

    private static final Locale TR_LOCALE = new Locale("tr", "TR");
    private final OnCityActionListener listener;
    private final NumberFormat currencyFormat;

    public CityAdapter(OnCityActionListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
        this.currencyFormat = NumberFormat.getNumberInstance(TR_LOCALE);
        this.currencyFormat.setMaximumFractionDigits(0);
    }

    private static final DiffUtil.ItemCallback<City> DIFF_CALLBACK = new DiffUtil.ItemCallback<City>() {
        @Override
        public boolean areItemsTheSame(@NonNull City oldItem, @NonNull City newItem) {
            return oldItem.getId() == newItem.getId();
        }

        @Override
        public boolean areContentsTheSame(@NonNull City oldItem, @NonNull City newItem) {
            return oldItem.isFavorite() == newItem.isFavorite()
                    && Objects.equals(oldItem.getName(), newItem.getName())
                    && Objects.equals(oldItem.getRegion(), newItem.getRegion())
                    && Objects.equals(oldItem.getCategory(), newItem.getCategory())
                    && Objects.equals(oldItem.getImageUrl(), newItem.getImageUrl())
                    && Double.compare(oldItem.getAvgHotelCost(), newItem.getAvgHotelCost()) == 0
                    && Double.compare(oldItem.getAvgFoodCost(), newItem.getAvgFoodCost()) == 0;
        }
    };

    @NonNull
    @Override
    public CityViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemCityBinding binding = ItemCityBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false
        );
        return new CityViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull CityViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    class CityViewHolder extends RecyclerView.ViewHolder {
        private final ItemCityBinding binding;

        CityViewHolder(ItemCityBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(City city) {
            binding.tvCityName.setText(city.getName());
            binding.tvCityRegion.setText(city.getRegion());
            binding.tvCityCategory.setText(city.getCategory());

            double dailyAvg = city.getAvgHotelCost() + city.getAvgFoodCost();
            binding.tvCityAvgCost.setText(
                    "Günlük Ort. Konaklama + Yemek: " + currencyFormat.format(dailyAvg) + " TL"
            );

            Glide.with(binding.ivCityImage.getContext())
                    .load(city.getImageUrl())
                    .placeholder(R.drawable.bg_city_placeholder)
                    .error(R.drawable.bg_city_placeholder)
                    .centerCrop()
                    .into(binding.ivCityImage);

            if (city.isFavorite()) {
                binding.btnFavoriteCity.setImageResource(R.drawable.ic_favorite_filled);
                binding.btnFavoriteCity.setColorFilter(
                        ContextCompat.getColor(binding.getRoot().getContext(), R.color.tm_favorite_active)
                );
            } else {
                binding.btnFavoriteCity.setImageResource(R.drawable.ic_favorite_border);
                binding.btnFavoriteCity.setColorFilter(
                        ContextCompat.getColor(binding.getRoot().getContext(), R.color.tm_favorite_inactive)
                );
            }

            binding.btnFavoriteCity.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onFavoriteToggled(city);
                }
            });

            binding.getRoot().setOnClickListener(v -> {
                if (listener != null) {
                    listener.onCityClicked(city);
                }
            });
        }
    }
}
