package com.tripmate.app.ui.ai;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import com.tripmate.app.data.local.AppDatabase;
import com.tripmate.app.data.local.entity.*;
import com.tripmate.app.data.repository.TripRepository;
import java.util.*;
import java.util.function.IntConsumer;

final class SelectionStore {
    // Recheck names inside a single transaction, even on a double tap.
    static void save(Context context, long id, List<Suggestions.Item> selected, IntConsumer done) {
        AppDatabase db=AppDatabase.getInstance(context.getApplicationContext());
        AppDatabase.DATABASE_EXECUTOR.execute(() -> {
            int[] count={0};
            try {
                db.runInTransaction((Runnable) () -> {
                    Trip t=db.tripDao().getTripByIdSync(id);
                    if (t==null) return;
                    long days=TripRepository.calculateTripDays(t.getStartDateMillis(),t.getEndDateMillis());
                    Map<String,TripPlace> places=new HashMap<>();
                    Set<String> bag=new HashSet<>();
                    for (TripPlace p:db.tripPlaceDao().getPlacesByTripIdSync(id))
                        places.put(Suggestions.key(p.getName()),p);
                    for (PackingItem p:db.packingDao().getItemsByTripIdSync(id))
                        bag.add(Suggestions.key(p.getItemName()));
                    for (Suggestions.Item item:selected) {
                        String key=Suggestions.key(item.name);
                        if (item.day==0) {
                            if (!bag.add(key)) continue;
                            db.packingDao().insert(new PackingItem(id,item.name,false,false));
                        } else if (item.day>days) continue;
                        else if (places.containsKey(key)) {
                            TripPlace p=places.get(key);
                            if (p.isVisited() || (p.getDayNumber()==item.day && item.slot.equals(p.getTimeSlot()))) continue;
                            db.tripPlaceDao().updateSchedule(p.getId(),item.day,item.slot);
                        } else {
                            TripPlace p=new TripPlace(id,item.name,"",t.getLat(),t.getLon(),false,
                                    "AI önerisi • Konum yaklaşık (şehir merkezi)",item.day,item.slot,places.size(),"");
                            db.tripPlaceDao().insert(p);
                            places.put(key,p);
                        }
                        count[0]++;
                    }
                });
            } catch (RuntimeException e) { count[0]=-1; }
            new Handler(Looper.getMainLooper()).post(() -> done.accept(count[0]));
        });
    }
}
