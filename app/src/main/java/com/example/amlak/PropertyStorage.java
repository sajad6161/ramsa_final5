
package com.example.amlak;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public final class PropertyStorage {
    private static final String PREF = "amlak_storage";
    private static final String LEGACY_PREF = "amlak_preferences";
    private static final String KEY = "properties";

    private PropertyStorage() {}

    public static synchronized JSONArray getProperties(Context c) {
        SharedPreferences p = c.getSharedPreferences(
                PREF, Context.MODE_PRIVATE);

        try {
            String value = p.getString(KEY, null);

            if (value == null) {
                value = c.getSharedPreferences(
                        LEGACY_PREF, Context.MODE_PRIVATE)
                        .getString(KEY, "[]");
            }

            JSONArray result = new JSONArray(value == null ? "[]" : value);
            // One-time migration from the legacy preference file.
            if (p.getString(KEY, null) == null && value != null) {
                p.edit().putString(KEY, result.toString()).commit();
            }
            return result;

        } catch (Exception e) {
            return new JSONArray();
        }
    }

    public static synchronized void saveProperties(Context c, JSONArray a) {
        // Commit synchronously: callers can safely finish the Activity immediately
        // after saving, and a subsequent process launch sees the committed snapshot.
        boolean saved = c.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .edit().putString(KEY, a == null ? "[]" : a.toString()).commit();
        if (!saved) throw new IllegalStateException("ذخیره اطلاعات املاک در حافظه ناموفق بود.");
    }

    public static synchronized void addProperty(Context c, JSONObject item) {
        JSONArray a = getProperties(c);
        a.put(item);
        saveProperties(c, a);
    }

    public static synchronized void updateProperty(
            Context c, int index, JSONObject item) {

        JSONArray a = getProperties(c);

        if (index >= 0 && index < a.length()) {
            try {
                a.put(index, item);
                saveProperties(c, a);

            } catch (JSONException e) {
                e.printStackTrace();
            }
        }
    }

    public static synchronized void deleteProperty(Context c, int index) {
        JSONArray old = getProperties(c);
        JSONArray fresh = new JSONArray();

        for (int i = 0; i < old.length(); i++) {
            if (i != index) {
                fresh.put(old.optJSONObject(i));
            }
        }

        saveProperties(c, fresh);
    }
}
