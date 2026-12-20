package com.tripmate.app.ui.detail;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.google.android.material.tabs.TabLayoutMediator;
import com.tripmate.app.R;
import com.tripmate.app.databinding.FragmentTripDetailBinding;
import com.tripmate.app.viewmodel.TripViewModel;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Seçilen tripId üzerinden Seyahat Planı, Bütçe & Harcama ve Valiz & Hazırlık alt modüllerini yönetir.
 */
public class TripDetailFragment extends Fragment {

    public static final int TAB_PLAN = 0;
    public static final int TAB_BUDGET = 1;
    public static final int TAB_PACKING = 2;

    private static final String ARG_TRIP_ID = "arg_trip_id";
    private static final String ARG_INITIAL_TAB = "arg_initial_tab";
    private static final Locale TR_LOCALE = new Locale("tr", "TR");

    private FragmentTripDetailBinding binding;
    private TripViewModel tripViewModel;
    private long tripId;
    private int initialTab;

    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy", TR_LOCALE);

    public static TripDetailFragment newInstance(long tripId, int initialTab) {
        TripDetailFragment fragment = new TripDetailFragment();
        Bundle args = new Bundle();
        args.putLong(ARG_TRIP_ID, tripId);
        args.putInt(ARG_INITIAL_TAB, initialTab);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            tripId = getArguments().getLong(ARG_TRIP_ID, -1L);
            initialTab = getArguments().getInt(ARG_INITIAL_TAB, TAB_PLAN);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTripDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tripViewModel = new ViewModelProvider(requireActivity()).get(TripViewModel.class);

        binding.toolbarTripDetail.setNavigationOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack()
        );

        binding.toolbarTripDetail.getMenu().add("TripMate AI")
                .setShowAsActionFlags(android.view.MenuItem.SHOW_AS_ACTION_ALWAYS)
                .setOnMenuItemClickListener(item -> {
                    startActivity(new android.content.Intent(requireContext(),
                            com.tripmate.app.ui.ai.AiActivity.class).putExtra("tripId", tripId));
                    return true;
                });
        setupViewPager();
        observeTripHeader();
    }

    private void setupViewPager() {
        binding.viewPagerTripDetail.setAdapter(new FragmentStateAdapter(this) {
            @NonNull
            @Override
            public Fragment createFragment(int position) {
                if (position == TAB_BUDGET) {
                    return BudgetFragment.newInstance(tripId);
                } else if (position == TAB_PACKING) {
                    return PackingFragment.newInstance(tripId);
                }
                return PlanFragment.newInstance(tripId);
            }

            @Override
            public int getItemCount() {
                return 3;
            }
        });

        new TabLayoutMediator(binding.tabLayoutTripDetail, binding.viewPagerTripDetail, (tab, position) -> {
            if (position == TAB_PLAN) {
                tab.setText(R.string.tab_plan);
            } else if (position == TAB_BUDGET) {
                tab.setText(R.string.tab_budget);
            } else {
                tab.setText(R.string.tab_packing);
            }
        }).attach();

        if (initialTab >= 0 && initialTab < 3) {
            binding.viewPagerTripDetail.setCurrentItem(initialTab, false);
        }
    }

    private void observeTripHeader() {
        tripViewModel.getTripById(tripId).observe(getViewLifecycleOwner(), trip -> {
            if (binding == null || trip == null) {
                return;
            }
            binding.toolbarTripDetail.setTitle(trip.getCityName());
            String subtitle = dateFormat.format(new Date(trip.getStartDateMillis()))
                    + " - "
                    + dateFormat.format(new Date(trip.getEndDateMillis()));
            binding.toolbarTripDetail.setSubtitle(subtitle);

            tripViewModel.loadDetailWeatherIfNeeded(trip, false);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
