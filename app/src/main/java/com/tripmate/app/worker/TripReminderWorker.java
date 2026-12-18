package com.tripmate.app.worker;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.tripmate.app.R;
import com.tripmate.app.data.local.AppDatabase;
import com.tripmate.app.data.local.entity.PackingItem;
import com.tripmate.app.data.local.entity.Trip;
import com.tripmate.app.ui.MainActivity;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Seyahat başlangıcından 24 saat önce tetiklenerek kullanıcıya seyahat adını
 * ve valiz doluluk oranını içeren bildirim gönderen WorkManager görevi.
 */
public class TripReminderWorker extends Worker {

    public static final String KEY_TRIP_ID = "key_trip_id";
    private static final String CHANNEL_ID = "tripmate_trip_reminders";
    private static final String WORK_PREFIX = "trip_reminder_";

    public TripReminderWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    public static void scheduleReminder(Context context, Trip trip) {
        if (context == null || trip == null) {
            return;
        }
        long triggerTime = trip.getStartDateMillis() - TimeUnit.HOURS.toMillis(24);
        long delayMillis = triggerTime - System.currentTimeMillis();

        String uniqueName = WORK_PREFIX + trip.getId();
        WorkManager workManager = WorkManager.getInstance(context.getApplicationContext());

        if (delayMillis <= 0) {
            // 24 saatten az kaldıysa veya geçmişse eski planlı bildirimi iptal et
            workManager.cancelUniqueWork(uniqueName);
            return;
        }

        Data inputData = new Data.Builder()
                .putLong(KEY_TRIP_ID, trip.getId())
                .build();

        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(TripReminderWorker.class)
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .setInputData(inputData)
                .addTag(uniqueName)
                .build();

        workManager.enqueueUniqueWork(uniqueName, ExistingWorkPolicy.REPLACE, request);
    }

    public static void cancelReminder(Context context, long tripId) {
        if (context == null) {
            return;
        }
        WorkManager.getInstance(context.getApplicationContext())
                .cancelUniqueWork(WORK_PREFIX + tripId);
    }

    @NonNull
    @Override
    public Result doWork() {
        long tripId = getInputData().getLong(KEY_TRIP_ID, -1L);
        if (tripId <= 0) {
            return Result.success();
        }

        Context context = getApplicationContext();
        AppDatabase db = AppDatabase.getInstance(context);
        Trip trip = db.tripDao().getTripByIdSync(tripId);
        if (trip == null) {
            return Result.success();
        }

        List<PackingItem> items = db.packingDao().getItemsByTripIdSync(tripId);
        int total = items != null ? items.size() : 0;
        int packed = 0;
        if (items != null) {
            for (PackingItem item : items) {
                if (item.isPacked()) {
                    packed++;
                }
            }
        }
        int packingPercent = total > 0 ? Math.round((packed * 100f) / total) : 0;

        showNotification(context, trip, packingPercent, packed, total);
        return Result.success();
    }

    private void showNotification(Context context, Trip trip, int percent, int packed, int total) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                return;
            }
        }

        createNotificationChannel(context);

        Intent openIntent = new Intent(context, MainActivity.class);
        openIntent.putExtra(MainActivity.EXTRA_OPEN_TRIP_ID, trip.getId());
        openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                (int) trip.getId(),
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        String title = String.format(Locale.getDefault(), "%s seyahatin yarın başlıyor!", trip.getCityName());
        String content = String.format(
                Locale.getDefault(),
                "Valiz doluluk oranı: %%%d (%d/%d eşya hazır). Son kontrollerini yap!",
                percent, packed, total
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_luggage)
                .setContentTitle(title)
                .setContentText(content)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(content))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        NotificationManagerCompat.from(context).notify((int) (1000 + trip.getId()), builder.build());
    }

    private void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Seyahat Hatırlatıcıları",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Seyahatten 1 gün önce valiz ve hazırlık bildirimi gönderir.");
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }
}
