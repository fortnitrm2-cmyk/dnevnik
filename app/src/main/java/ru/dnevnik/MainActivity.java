package ru.dnevnik;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.time.LocalDate;
import java.util.*;

public class MainActivity extends Activity {
    private static final String[] TABS = {"ДЗ", "Уроки", "Оценки"}, KEYS = {"hw", "les", "gr"},
            DAYS = {"Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"};
    private JSONObject db;
    private int tab, day = LocalDate.now().getDayOfWeek().getValue() - 1;
    private LinearLayout root;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        Reminder.schedule(this);
    }

    @Override protected void onResume() {
        super.onResume();
        db = Store.load(this);
        render();
    }

    @Override protected void onPause() {
        super.onPause();
        StreakWidget.refresh(this);
    }

    private void render() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 32, 32, 32);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);

        TextView head = text("🔥 " + Store.streak(db) + " дн." + (Store.doneToday(db) ? " · сегодня засчитано" : ""));
        head.setTextSize(26);
        LinearLayout tabs = row();
        for (int i = 0; i < TABS.length; i++) {
            final int n = i;
            button(tabs, (i == tab ? "● " : "") + TABS[i], () -> { tab = n; render(); });
        }
        if (tab == 1) {
            Spinner sp = new Spinner(this);
            sp.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, DAYS));
            sp.setSelection(day);
            sp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                public void onItemSelected(AdapterView<?> a, View v, int pos, long id) { if (pos != day) { day = pos; render(); } }
                public void onNothingSelected(AdapterView<?> a) { }
            });
            root.addView(sp);
        }
        button(row(), "🎮 Кликер и игры", () -> startActivity(new Intent(this, GameActivity.class)));
        list();
        LinearLayout bottom = row();
        button(bottom, "+ Добавить", this::add);
        button(bottom, "Напоминание", this::pickTime);
        button(bottom, "Копия", this::backup);
    }

    private void list() {
        JSONArray a = Store.arr(db, KEYS[tab]);
        List<JSONObject> items = new ArrayList<>();
        for (int i = 0; i < a.length(); i++) {
            JSONObject x = a.optJSONObject(i);
            if (tab != 1 || x.optInt("w") == day) items.add(x);
        }
        String order = tab == 1 ? "a" : "d";
        items.sort(Comparator.comparing(x -> x.optString(order)));
        double sum = 0, weight = 0;
        for (JSONObject x : items) {
            String s = x.optString("s");
            View v;
            if (tab == 0) {
                CheckBox c = new CheckBox(this);
                c.setText(s + ": " + x.optString("t") + "\n" + x.optString("d"));
                c.setChecked(x.optBoolean("done"));
                c.setOnCheckedChangeListener((btn, on) -> {
                    try {
                        x.put("done", on);
                        if (on) {
                            Store.markToday(db);
                            getSystemService(NotificationManager.class).cancel(1);
                        }
                    } catch (JSONException ignored) { }
                    Store.save(this, db);
                    render();
                });
                root.addView(c);
                v = c;
            } else if (tab == 1) {
                v = text(x.optString("a") + "–" + x.optString("b") + "  " + s + "  " + x.optString("r"));
            } else {
                v = text(s + ": " + x.optString("v") + "   " + x.optString("d"));
                try {
                    double n = Double.parseDouble(x.optString("v"));
                    double cr = x.optDouble("cr", 1);
                    sum += n * cr;
                    weight += cr;
                } catch (NumberFormatException ignored) { }
            }
            v.setPadding(v.getPaddingLeft(), 24, 0, 24);
            v.setOnLongClickListener(view -> { confirmDelete(x); return true; });
        }
        if (items.isEmpty()) text("Пусто. Нажми «+ Добавить».");
        if (weight > 0) text(String.format(Locale.US, "Средний балл: %.2f", sum / weight));
    }

    private void confirmDelete(JSONObject x) {
        new AlertDialog.Builder(this).setMessage("Удалить запись?")
                .setPositiveButton("Удалить", (d, w) -> {
                    JSONArray a = Store.arr(db, KEYS[tab]);
                    for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i) == x) { a.remove(i); break; }
                    Store.save(this, db);
                    render();
                }).setNegativeButton("Отмена", null).show();
    }

    private void add() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        EditText s = field(form, "Предмет", "");
        EditText t = tab == 0 ? field(form, "Что задано", "") : null;
        EditText d = tab == 0 ? field(form, "Дата ГГГГ-ММ-ДД", LocalDate.now().plusDays(1).toString()) : null;
        EditText from = tab == 1 ? field(form, "Начало", "08:30") : null;
        EditText to = tab == 1 ? field(form, "Конец", "09:15") : null;
        EditText room = tab == 1 ? field(form, "Кабинет", "") : null;
        EditText grade = tab == 2 ? field(form, "Оценка", "") : null;
        new AlertDialog.Builder(this).setTitle("Новая запись").setView(form)
                .setPositiveButton("Сохранить", (dlg, w) -> {
                    if (val(s).isEmpty()) return;
                    try {
                        JSONObject x = new JSONObject().put("id", System.currentTimeMillis()).put("s", val(s));
                        if (tab == 0) x.put("t", val(t)).put("d", val(d));
                        if (tab == 1) x.put("w", day).put("a", val(from)).put("b", val(to)).put("r", val(room));
                        if (tab == 2) x.put("v", val(grade)).put("d", LocalDate.now().toString());
                        Store.arr(db, KEYS[tab]).put(x);
                    } catch (JSONException ignored) { }
                    Store.save(this, db);
                    render();
                }).setNegativeButton("Отмена", null).show();
    }

    private void pickTime() {
        SharedPreferences p = Store.prefs(this);
        new TimePickerDialog(this, (v, h, m) -> {
            p.edit().putInt("h", h).putInt("m", m).apply();
            Reminder.schedule(this);
            Toast.makeText(this, String.format(Locale.US, "Напомню в %02d:%02d", h, m), Toast.LENGTH_SHORT).show();
        }, p.getInt("h", 19), p.getInt("m", 0), true).show();
    }

    private void backup() {
        EditText box = new EditText(this);
        box.setMaxLines(8);
        box.setText(db.toString());
        new AlertDialog.Builder(this).setTitle("Копия: скопируй или вставь свою").setView(box)
                .setPositiveButton("Восстановить", (d, w) -> {
                    try {
                        JSONObject x = new JSONObject(val(box));
                        x.getJSONArray("hw");
                        x.getJSONArray("les");
                        x.getJSONArray("gr");
                        db = x;
                        Store.save(this, db);
                        render();
                    } catch (JSONException e) {
                        Toast.makeText(this, "Не та копия", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNeutralButton("Скопировать", (d, w) -> getSystemService(ClipboardManager.class)
                        .setPrimaryClip(ClipData.newPlainText("dnevnik", db.toString())))
                .setNegativeButton("Закрыть", null).show();
    }

    private static String val(EditText e) { return e.getText().toString().trim(); }

    private EditText field(LinearLayout form, String hint, String value) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setText(value);
        form.addView(e);
        return e;
    }

    private TextView text(String s) {
        TextView v = new TextView(this);
        v.setText(s);
        v.setTextSize(17);
        root.addView(v);
        return v;
    }

    private LinearLayout row() {
        LinearLayout r = new LinearLayout(this);
        root.addView(r);
        return r;
    }

    private void button(LinearLayout parent, String label, Runnable action) {
        Button b = new Button(this);
        b.setText(label);
        b.setOnClickListener(v -> action.run());
        parent.addView(b, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
    }
}
