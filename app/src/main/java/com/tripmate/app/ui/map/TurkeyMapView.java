package com.tripmate.app.ui.map;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.tripmate.app.R;
import com.tripmate.app.data.local.entity.City;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 81 ilin gerçek enlem/boylam projeksiyonuyla çalışan, API anahtarı gerektirmeyen
 * çevrimdışı interaktif "Türkiye Gezi Haritam" bileşeni.
 */
public class TurkeyMapView extends View {

    public interface OnCitySelectedListener {
        void onCitySelected(City city);
    }

    private static final double MIN_LON = 25.5;
    private static final double MAX_LON = 45.0;
    private static final double MIN_LAT = 35.6;
    private static final double MAX_LAT = 42.3;
    private static final Locale TR_LOCALE = new Locale("tr", "TR");

    // Türkiye ana silueti (lon, lat çiftleri)
    private static final double[][] TURKEY_OUTLINE = {
            {26.1, 40.0}, {26.6, 41.7}, {28.0, 41.9}, {29.0, 41.2}, {30.5, 41.1},
            {32.3, 41.7}, {35.1, 42.0}, {36.3, 41.3}, {38.4, 40.9}, {40.5, 41.1},
            {41.8, 41.5}, {43.5, 41.1}, {44.7, 39.7}, {44.3, 37.3}, {42.4, 37.2},
            {40.5, 37.1}, {38.8, 36.8}, {36.6, 36.7}, {36.1, 35.9}, {35.3, 36.7},
            {33.2, 36.1}, {30.7, 36.9}, {29.1, 36.5}, {27.3, 37.0}, {26.4, 38.4},
            {26.7, 39.3}, {26.1, 40.0}
    };

    private final Paint outlineFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outlineStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint unvisitedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint plannedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint visitedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint selectedRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path outlinePath = new Path();

    private List<City> cities = new ArrayList<>();
    private Set<String> visitedCityNames = new HashSet<>();
    private Set<String> plannedCityNames = new HashSet<>();
    private City selectedCity;
    private OnCitySelectedListener listener;

    public TurkeyMapView(Context context) {
        super(context);
        init(context);
    }

    public TurkeyMapView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public TurkeyMapView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        outlineFillPaint.setStyle(Paint.Style.FILL);
        outlineFillPaint.setColor(ContextCompat.getColor(context, R.color.tm_surface_variant));

        outlineStrokePaint.setStyle(Paint.Style.STROKE);
        outlineStrokePaint.setStrokeWidth(3f);
        outlineStrokePaint.setColor(ContextCompat.getColor(context, R.color.tm_outline));

        unvisitedPaint.setStyle(Paint.Style.FILL);
        unvisitedPaint.setColor(Color.parseColor("#94A3B8"));

        plannedPaint.setStyle(Paint.Style.FILL);
        plannedPaint.setColor(ContextCompat.getColor(context, R.color.tm_secondary));

        visitedPaint.setStyle(Paint.Style.FILL);
        visitedPaint.setColor(ContextCompat.getColor(context, R.color.tm_success));

        selectedRingPaint.setStyle(Paint.Style.STROKE);
        selectedRingPaint.setStrokeWidth(4.5f);
        selectedRingPaint.setColor(ContextCompat.getColor(context, R.color.tm_primary));

        labelPaint.setColor(ContextCompat.getColor(context, R.color.tm_on_surface));
        labelPaint.setTextSize(26f);
        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setFakeBoldText(true);
    }

    public void setMapData(List<City> cities, Set<String> visitedNames, Set<String> plannedNames) {
        this.cities = cities != null ? new ArrayList<>(cities) : new ArrayList<>();
        this.visitedCityNames = visitedNames != null ? new HashSet<>(visitedNames) : new HashSet<>();
        this.plannedCityNames = plannedNames != null ? new HashSet<>(plannedNames) : new HashSet<>();
        invalidate();
    }

    public void setOnCitySelectedListener(OnCitySelectedListener listener) {
        this.listener = listener;
    }

    private float lonToX(double lon) {
        float pad = getWidth() * 0.05f;
        float usableW = getWidth() - (2 * pad);
        return (float) (pad + ((lon - MIN_LON) / (MAX_LON - MIN_LON)) * usableW);
    }

    private float latToY(double lat) {
        float pad = getHeight() * 0.12f;
        float usableH = getHeight() - (2 * pad);
        return (float) (pad + ((MAX_LAT - lat) / (MAX_LAT - MIN_LAT)) * usableH);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (getWidth() <= 0 || getHeight() <= 0) {
            return;
        }

        // Türkiye siluetini çiz
        outlinePath.reset();
        for (int i = 0; i < TURKEY_OUTLINE.length; i++) {
            float x = lonToX(TURKEY_OUTLINE[i][0]);
            float y = latToY(TURKEY_OUTLINE[i][1]);
            if (i == 0) {
                outlinePath.moveTo(x, y);
            } else {
                outlinePath.lineTo(x, y);
            }
        }
        outlinePath.close();
        canvas.drawPath(outlinePath, outlineFillPaint);
        canvas.drawPath(outlinePath, outlineStrokePaint);

        float baseRadius = Math.max(7f, getWidth() * 0.0115f);

        // 81 il noktalarını çiz
        for (City city : cities) {
            float cx = lonToX(city.getLon());
            float cy = latToY(city.getLat());
            String key = city.getName() != null ? city.getName().trim().toLowerCase(TR_LOCALE) : "";

            boolean isVisited = visitedCityNames.contains(key);
            boolean isPlanned = plannedCityNames.contains(key);

            Paint dotPaint = isVisited ? visitedPaint : (isPlanned ? plannedPaint : unvisitedPaint);
            float radius = (isVisited || isPlanned) ? baseRadius * 1.35f : baseRadius;

            canvas.drawCircle(cx, cy, radius, dotPaint);

            if (selectedCity != null && selectedCity.getId() == city.getId()) {
                canvas.drawCircle(cx, cy, radius + 6f, selectedRingPaint);
            }
        }

        // Seçili ilin etiketini en üstte göster
        if (selectedCity != null) {
            float cx = lonToX(selectedCity.getLon());
            float cy = latToY(selectedCity.getLat());
            float clampedX = Math.max(80f, Math.min(getWidth() - 80f, cx));
            float textY = cy > 55f ? cy - 22f : cy + 40f;
            canvas.drawText(selectedCity.getName(), clampedX, textY, labelPaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_UP && !cities.isEmpty()) {
            float touchX = event.getX();
            float touchY = event.getY();
            City nearest = null;
            float bestDistSq = Float.MAX_VALUE;
            float maxThresholdSq = 64f * 64f;

            for (City city : cities) {
                float cx = lonToX(city.getLon());
                float cy = latToY(city.getLat());
                float dx = touchX - cx;
                float dy = touchY - cy;
                float distSq = dx * dx + dy * dy;
                if (distSq < bestDistSq && distSq <= maxThresholdSq) {
                    bestDistSq = distSq;
                    nearest = city;
                }
            }

            if (nearest != null) {
                selectedCity = nearest;
                invalidate();
                if (listener != null) {
                    listener.onCitySelected(nearest);
                }
                performClick();
                return true;
            }
        }
        return true;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }
}
