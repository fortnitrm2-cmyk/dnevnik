package ru.dnevnik;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.*;
import java.time.LocalDate;

/** Хранилище. Формат JSON тот же, что у веб-версии. */
final class Store {
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("dnevnik", Context.MODE_PRIVATE); }

    static JSONObject load(Context c) {
        try { return new JSONObject(prefs(c).getString("db", "{}")); }
        catch (JSONException e) { return new JSONObject(); }
    }

    static void save(Context c, JSONObject db) { prefs(c).edit().putString("db", db.toString()).apply(); }

    static JSONArray arr(JSONObject db, String key) {
        JSONArray a = db.optJSONArray(key);
        if (a == null) {
            a = new JSONArray();
            try { db.put(key, a); } catch (JSONException ignored) { }
        }
        return a;
    }

    static boolean doneToday(JSONObject db) {
        JSONObject g = db.optJSONObject("game");
        return g != null && LocalDate.now().toString().equals(g.optString("last"));
    }

    /** Стрик сгорает, если пропущен целый день. */
    static int streak(JSONObject db) {
        JSONObject g = db.optJSONObject("game");
        if (g == null) return 0;
        String last = g.optString("last");
        boolean alive = last.equals(LocalDate.now().toString()) || last.equals(LocalDate.now().minusDays(1).toString());
        return alive ? g.optInt("streak") : 0;
    }

    static void markToday(JSONObject db) throws JSONException {
        if (doneToday(db)) return;
        int next = streak(db) + 1;
        JSONObject g = db.optJSONObject("game");
        if (g == null) { g = new JSONObject(); db.put("game", g); }
        g.put("streak", next).put("last", LocalDate.now().toString());
    }
}
