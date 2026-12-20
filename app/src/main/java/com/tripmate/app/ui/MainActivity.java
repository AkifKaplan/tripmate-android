package com.tripmate.app.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.tripmate.app.R;
import com.tripmate.app.data.repository.TripRepository;
import com.tripmate.app.databinding.ActivityMainBinding;
import com.tripmate.app.ui.detail.TripDetailFragment;
import com.tripmate.app.ui.explore.CityDetailFragment;
import com.tripmate.app.ui.explore.ExploreFragment;
import com.tripmate.app.ui.home.HomeFragment;
import com.tripmate.app.ui.map.TurkeyMapFragment;
import com.tripmate.app.ui.roadtrip.RoadTripFragment;
import com.tripmate.app.ui.settings.SettingsFragment;

/**
 * BottomNavigationView (Ana Ekran, Keşfet, Ayarlar) ana barındırıcı Activity.
 */
public class MainActivity extends AppCompatActivity {

    public static final String EXTRA_OPEN_TRIP_ID = "extra_open_trip_id";

    private ActivityMainBinding binding;

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                // İzin sonucu TripReminderWorker tarafından çalışma zamanında da kontrol edilir.
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Kayıtlı karanlık/aydınlık tema tercihini uygula
        boolean isDark = TripRepository.getInstance(this).isDarkModeEnabled();
        AppCompatDelegate.setDefaultNightMode(
                isDark ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO
        );

        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // İlk açılışta 81 il verisini Offline-First olarak garanti altına al
        TripRepository.getInstance(this).ensureCitiesLoaded();

        requestNotificationPermissionIfNeeded();
        setupNavigation(savedInstanceState);
        handleNotificationIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleNotificationIntent(intent);
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }

    private void setupNavigation(Bundle savedInstanceState) {
        getSupportFragmentManager().addOnBackStackChangedListener(() -> {
            int backStackCount = getSupportFragmentManager().getBackStackEntryCount();
            binding.bottomNavigation.setVisibility(backStackCount == 0 ? View.VISIBLE : View.GONE);
        });

        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_home) {
                showRootFragment(new HomeFragment());
                return true;
            } else if (itemId == R.id.nav_explore) {
                showRootFragment(new ExploreFragment());
                return true;
            } else if (itemId == R.id.nav_settings) {
                showRootFragment(new SettingsFragment());
                return true;
            }
            return false;
        });

        if (savedInstanceState == null) {
            binding.bottomNavigation.setSelectedItemId(R.id.nav_home);
        } else {
            int backStackCount = getSupportFragmentManager().getBackStackEntryCount();
            binding.bottomNavigation.setVisibility(backStackCount == 0 ? View.VISIBLE : View.GONE);
        }
    }

    private void handleNotificationIntent(Intent intent) {
        if (intent != null && intent.hasExtra(EXTRA_OPEN_TRIP_ID)) {
            long tripId = intent.getLongExtra(EXTRA_OPEN_TRIP_ID, -1L);
            intent.removeExtra(EXTRA_OPEN_TRIP_ID);
            if (tripId > 0) {
                openTripDetail(tripId, TripDetailFragment.TAB_PACKING);
            }
        }
    }

    private void showRootFragment(Fragment fragment) {
        getSupportFragmentManager().popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
        binding.bottomNavigation.setVisibility(View.VISIBLE);
    }

    public void switchToExploreTab() {
        binding.bottomNavigation.setSelectedItemId(R.id.nav_explore);
    }

    public void openCityDetail(int cityId) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, CityDetailFragment.newInstance(cityId))
                .addToBackStack("city_detail")
                .commit();
    }

    public void openTripDetail(long tripId, int initialTab) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, TripDetailFragment.newInstance(tripId, initialTab))
                .addToBackStack("trip_detail")
                .commit();
    }

    public void openTurkeyMap() {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, new TurkeyMapFragment())
                .addToBackStack("turkey_map")
                .commit();
    }

    public void openRoadTripPlanner() {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, new RoadTripFragment())
                .addToBackStack("road_trip")
                .commit();
    }
}
