package ru.dnevnik;

import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.widget.RemoteViews;
import org.json.JSONObject;

public class StreakWidget extends AppWidgetProvider {
    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        JSONObject db = Store.load(c);
        boolean done = Store.doneToday(db);
        int s = Store.streak(db);
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        v.setTextViewText(R.id.streak, "🔥 " + s + (done ? "" : " ❗"));
        v.setTextViewText(R.id.phrase, done ? "Красота, до завтра!" : s > 0 ? "Я скучаю…" : "Начнём заново?");
        v.setImageViewResource(R.id.face, done ? R.drawable.drop_happy : R.drawable.drop_sad);
        v.setOnClickPendingIntent(R.id.root, PendingIntent.getActivity(c, 0,
                new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE));
        m.updateAppWidget(ids, v);
    }

    static void refresh(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        new StreakWidget().onUpdate(c, m, m.getAppWidgetIds(new ComponentName(c, StreakWidget.class)));
    }
}
