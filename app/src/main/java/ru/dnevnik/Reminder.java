package ru.dnevnik;

import android.app.*;
import android.content.*;
import org.json.*;
import java.time.*;

public class Reminder extends BroadcastReceiver {
    private static final String SHOW = "ru.dnevnik.REMIND";

    static void schedule(Context c) {
        SharedPreferences p = Store.prefs(c);
        ZonedDateTime now = ZonedDateTime.now();
        ZonedDateTime at = now.with(LocalTime.of(p.getInt("h", 19), p.getInt("m", 0)));
        if (!at.isAfter(now)) at = at.plusDays(1);
        PendingIntent pi = PendingIntent.getBroadcast(c, 0, new Intent(c, Reminder.class).setAction(SHOW),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        c.getSystemService(AlarmManager.class)
                .setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.toInstant().toEpochMilli(), pi);
    }

    @Override public void onReceive(Context c, Intent i) {
        if (SHOW.equals(i.getAction())) show(c);
        schedule(c);
        StreakWidget.refresh(c);
    }

    private void show(Context c) {
        JSONObject db = Store.load(c);
        if (Store.doneToday(db)) return;
        JSONArray hw = Store.arr(db, "hw");
        int open = 0;
        for (int k = 0; k < hw.length(); k++) if (!hw.optJSONObject(k).optBoolean("done")) open++;
        int s = Store.streak(db);
        String title = s > 0 ? "🔥 Стрик " + s + " дн. сгорит в полночь" : "🔥 Начни новый стрик";
        String text = open > 0 ? "Отметь хотя бы одно задание. Осталось: " + open : "Добавь задание и отметь его";
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("streak", "Дневной стрик", NotificationManager.IMPORTANCE_DEFAULT));
        PendingIntent tap = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        nm.notify(1, new Notification.Builder(c, "streak")
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(title).setContentText(text)
                .setContentIntent(tap).setAutoCancel(true).build());
    }
}
