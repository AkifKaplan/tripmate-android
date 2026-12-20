package com.tripmate.app.ui.ai;

import java.util.*;

final class Suggestions {
    static final Locale TR = new Locale("tr", "TR");
    static String key(String s) {
        return s == null ? "" : s.trim().toLowerCase(TR).replaceAll("[^\\p{L}\\p{N}]", "");
    }

    static final class Item {
        final String name, slot;
        final int day;
        Item(String name, int day, String slot) {
            this.name = name;
            this.day = day;
            this.slot = slot;
        }
        String label() { return day == 0 ? name : day + ". gün · " + slot + " · " + name; }
    }

    static List<Item> parse(String text, boolean packing, int days) {
        List<Item> items = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String line : text.split("\n")) {
            String[] fields = line.replaceAll("[*`#]", "").trim().replaceFirst("^[-•]\\s*", "").split("\\|");
            if (fields.length != (packing ? 2 : 4)) continue;
            int day = 0;
            String slot = "";
            if (packing) {
                if (!fields[0].trim().equals("ESYA")) continue;
            } else {
                if (!fields[0].trim().equals("YER")) continue;
                try { day = Integer.parseInt(fields[1].trim()); }
                catch (NumberFormatException e) { continue; }
                slot = fields[2].trim();
                if (day < 1 || day > days || !Arrays.asList("Sabah","Öğle","Akşam","Esnek").contains(slot)) continue;
            }
            String name = fields[fields.length - 1].trim();
            if (name.length() > 80 || key(name).isEmpty() || !seen.add(key(name))) continue;
            items.add(new Item(name, day, slot));
            if (items.size() >= 42) break;
        }
        return items;
    }
}
