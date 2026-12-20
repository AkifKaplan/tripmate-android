package com.tripmate.app.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import com.tripmate.app.R;
import com.tripmate.app.data.local.AppDatabase;
import com.tripmate.app.data.local.entity.PackingItem;
import com.tripmate.app.data.local.entity.Trip;
import com.tripmate.app.data.repository.TripRepository;
import com.tripmate.app.ui.MainActivity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Telefon ana ekranına eklenebilen TripMate Geri Sayım ve Valiz Doluluk Widget'ı.
 */
public class TripCountdownWidgetProvider extends AppWidgetProvider {

    private static final Locale TR_LOCALE = new Locale("tr", "TR");
    private static final long MILLIS_PER_DAY = 86_400_000L;

    public static void refreshAllWidgets(Context context) {
        if (context == null) {
            return;
        }
        Context appCtx = context.getApplicationContext();
        AppWidgetManager manager = AppWidgetManager.getInstance(appCtx);
        ComponentName component = new ComponentName(appCtx, TripCountdownWidgetProvider.class);
        int[] ids = manager.getAppWidgetIds(component);
        if (ids == null || ids.length == 0) {
            return;
        }
        Intent updateIntent = new Intent(appCtx, TripCountdownWidgetProvider.class);
        updateIntent.setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE);
        updateIntent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids);
        appCtx.sendBroadcast(updateIntent);
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        if (appWidgetIds == null || appWidgetIds.length == 0) {
            return;
        }
        final PendingResult pendingResult = goAsync();
        final Context appCtx = context.getApplicationContext();

        AppDatabase.DATABASE_EXECUTOR.execute(() -> {
            try {
                AppDatabase db = AppDatabase.getInstance(appCtx);
                List<Trip> trips = db.tripDao().getAllTripsSync();
                Trip targetTrip = pickNearestTrip(trips);

                int packingPercent = 0;
                int packedCount = 0;
                int totalPacking = 0;
                if (targetTrip != null) {
                    List<PackingItem> items = db.packingDao().getItemsByTripIdSync(targetTrip.getId());
                    if (items != null) {
                        totalPacking = items.size();
                        for (PackingItem item : items) {
                            if (item.isPacked()) {
                                packedCount++;
                            }
                        }
                        packingPercent = totalPacking > 0 ? Math.round((packedCount * 100f) / totalPacking) : 0;
                    }
                }

                for (int appWidgetId : appWidgetIds) {
                    RemoteViews views = buildRemoteViews(
                            appCtx, targetTrip, packingPercent, packedCount, totalPacking
                    );
                    appWidgetManager.updateAppWidget(appWidgetId, views);
                }
            } finally {
                pendingResult.finish();
            }
        });
    }

    private Trip pickNearestTrip(List<Trip> trips) {
        if (trips == null || trips.isEmpty()) {
            return null;
        }
        long todayStart = TripRepository.toStartOfDayMillis(System.currentTimeMillis());
        for (Trip t : trips) {
            if (TripRepository.toStartOfDayMillis(t.getEndDateMillis()) >= todayStart) {
                return t;
            }
        }
        return trips.get(trips.size() - 1);
    }

    private RemoteViews buildRemoteViews(Context context,
                                         Trip trip,
                                         int packingPercent,
                                         int packedCount,
                                         int totalPacking) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_trip_countdown);

        Intent launchIntent = new Intent(context, MainActivity.class);
        launchIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        if (trip == null) {
            views.setTextViewText(R.id.tvWidgetCity, "TripMate");
            views.setTextViewText(R.id.tvWidgetCountdown, "Plan Yok");
            views.setTextViewText(R.id.tvWidgetDates, "Yeni bir seyahat planlamak için dokun");
            views.setTextViewText(R.id.tvWidgetPacking, "81 il seni bekliyor!");
            views.setProgressBar(R.id.progressWidgetPacking, 100, 0, false);
        } else {
            launchIntent.putExtra(MainActivity.EXTRA_OPEN_TRIP_ID, trip.getId());

            String title = (trip.getOriginCityName() != null && !trip.getOriginCityName().isEmpty()
                    && !trip.getCityName().contains("→"))
                    ? trip.getOriginCityName() + " → " + trip.getCityName()
                    : trip.getCityName();
            views.setTextViewText(R.id.tvWidgetCity, title);

            long todayStart = TripRepository.toStartOfDayMillis(System.currentTimeMillis());
            long startDay = TripRepository.toStartOfDayMillis(trip.getStartDateMillis());
            long endDay = TripRepository.toStartOfDayMillis(trip.getEndDateMillis());

            String countdown;
            if (endDay < todayStart) {
                countdown = "Tamamlandı";
            } else if (startDay <= todayStart) {
                countdown = "Devam Ediyor";
            } else {
                long daysLeft = (startDay - todayStart) / MILLIS_PER_DAY;
                countdown = daysLeft == 0 ? "Bugün!" : daysLeft + " gün kaldı";
            }
            views.setTextViewText(R.id.tvWidgetCountdown, countdown);

            SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy", TR_LOCALE);
            String dateStr = dateFormat.format(new Date(trip.getStartDateMillis()))
                    + " - " + dateFormat.format(new Date(trip.getEndDateMillis()));
            views.setTextViewText(R.id.tvWidgetDates, dateStr);
            views.setTextViewText(
                    R.id.tvWidgetPacking,
                    "Valiz Hazırlığı: %" + packingPercent + " (" + packedCount + "/" + totalPacking + ")"
            );
            views.setProgressBar(R.id.progressWidgetPacking, 100, packingPercent, false);
        }

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                901,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        views.setOnClickPendingIntent(R.id.widgetRoot, pendingIntent);
        return views;
    }
}
