package ru.dnevnik;

import android.app.Activity;
import android.os.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;

public class GameActivity extends Activity {
    private static final String[] NAME = {"Палец", "Дождик", "Крепкий палец", "Туча", "Крит", "Гроза", "Комбо", "Океан"};
    private static final String[] INFO = {"+1 за тап", "+1 в сек", "+3 за тап", "+5 в сек", "5% на ×10", "пассив ×2", "тап ×2", "всё ×3"};
    private static final int[] COST = {15, 50, 100, 400, 600, 2500, 3000, 25000}, MAX = {10, 10, 10, 10, 5, 3, 3, 1};
    private static final int[][] TIERS = {{0}, {1, 2}, {3, 4}, {5, 6}, {7}}, NEED = {{}, {0}, {0}, {1}, {2}, {3}, {4}, {5, 6}};

    private final Handler timer = new Handler(Looper.getMainLooper());
    private final Random rnd = new Random();
    private JSONObject db, g;
    private LinearLayout root;
    private TextView total;
    private boolean playing;

    @Override protected void onResume() {
        super.onResume();
        db = Store.load(this);
        g = db.optJSONObject("clicker");
        if (g == null) g = new JSONObject();
        long now = System.currentTimeMillis();
        long away = Math.min(28800, Math.max(0, (now - g.optLong("t", now)) / 1000));
        add(away * passive());
        clicker();
    }

    @Override protected void onPause() {
        super.onPause();
        timer.removeCallbacksAndMessages(null);
        add(0);
    }

    @Override public void onBackPressed() {
        if (playing) clicker(); else super.onBackPressed();
    }

    private int lv(int i) { return g.optInt("u" + i); }
    private double drops() { return g.optDouble("drops", 0); }
    private double all() { return lv(7) > 0 ? 3 : 1; }
    private double passive() { return (lv(1) + 5 * lv(3)) * Math.pow(2, lv(5)) * all(); }
    private double tap() { return (1 + lv(0) + 3 * lv(2)) * Math.pow(2, lv(6)) * all(); }

    private void add(double n) {
        try {
            g.put("drops", drops() + n).put("t", System.currentTimeMillis());
            db.put("clicker", g);
        } catch (JSONException ignored) { }
        Store.save(this, db);
        if (total != null) total.setText("💧 " + (long) drops());
    }

    private void screen(String title) {
        timer.removeCallbacksAndMessages(null);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(32, 32, 32, 32);
        ScrollView s = new ScrollView(this);
        s.addView(root);
        setContentView(s);
        total = text(title, 28);
    }

    private void clicker() {
        playing = false;
        screen("💧 " + (long) drops());
        text("за тап " + (long) tap() + " · в секунду " + (long) passive(), 15);
        button(root, "💧 ТАП", () -> {
            boolean crit = rnd.nextInt(100) < 5 * lv(4);
            add(tap() * (crit ? 10 : 1));
        }).setMinHeight(300);
        for (int[] tier : TIERS) {
            text(tier[0] == 0 ? "Древо улучшений" : "│", 18);
            LinearLayout row = new LinearLayout(this);
            root.addView(row);
            for (int i : tier) node(row, i);
        }
        LinearLayout games = new LinearLayout(this);
        root.addView(games);
        button(games, "Поймай каплю", this::catchGame);
        button(games, "Быстрый счёт", this::mathGame);
        timer.postDelayed(new Runnable() {
            public void run() {
                add(passive());
                timer.postDelayed(this, 1000);
            }
        }, 1000);
    }

    private void node(LinearLayout row, int i) {
        boolean open = true;
        for (int p : NEED[i]) open &= lv(p) > 0;
        long price = Math.round(COST[i] * Math.pow(1.6, lv(i)));
        String state = !open ? "🔒" : lv(i) >= MAX[i] ? "МАКС" : price + " 💧";
        Button b = button(row, NAME[i] + " " + lv(i) + "/" + MAX[i] + "\n" + INFO[i] + "\n" + state, () -> {
            if (drops() < price) { Toast.makeText(this, "Не хватает капель", Toast.LENGTH_SHORT).show(); return; }
            try { g.put("u" + i, lv(i) + 1); } catch (JSONException ignored) { }
            add(-price);
            clicker();
        });
        b.setEnabled(open && lv(i) < MAX[i]);
    }

    private void catchGame() {
        playing = true;
        screen("Поймай каплю: 20 секунд");
        FrameLayout field = new FrameLayout(this);
        root.addView(field, new LinearLayout.LayoutParams(-1, 900));
        Button drop = new Button(this);
        drop.setText("💧");
        field.addView(drop, new FrameLayout.LayoutParams(160, 160));
        int[] score = {0};
        drop.setOnClickListener(v -> {
            total.setText("Поймано: " + ++score[0]);
            drop.setX(rnd.nextInt(Math.max(1, field.getWidth() - 160)));
            drop.setY(rnd.nextInt(Math.max(1, field.getHeight() - 160)));
        });
        timer.postDelayed(() -> finishGame("catch", score[0]), 20000);
    }

    private void mathGame() {
        playing = true;
        screen("Быстрый счёт: 30 секунд");
        TextView task = text("", 36);
        Button[] answers = new Button[4];
        for (int i = 0; i < 4; i++) answers[i] = button(root, "", () -> { });
        question(task, answers, new int[]{0});
    }

    private void question(TextView task, Button[] answers, int[] score) {
        if (score[0] == 0 && task.length() == 0) timer.postDelayed(() -> finishGame("math", score[0]), 30000);
        int a = 2 + rnd.nextInt(11), b = 2 + rnd.nextInt(11), right = rnd.nextInt(4);
        task.setText(a + " × " + b);
        for (int i = 0; i < 4; i++) {
            boolean ok = i == right;
            answers[i].setText(String.valueOf(a * b + (i - right) * a));
            answers[i].setOnClickListener(v -> {
                score[0] = Math.max(0, score[0] + (ok ? 1 : -1));
                total.setText("Очки: " + score[0]);
                question(task, answers, score);
            });
        }
    }

    private void finishGame(String key, int score) {
        int best = Math.max(score, g.optInt(key));
        try { g.put(key, best); } catch (JSONException ignored) { }
        add(score * 10);
        screen("Счёт: " + score);
        text("Рекорд: " + best + " · +" + score * 10 + " 💧", 18);
        button(root, "Назад", this::clicker);
    }

    private TextView text(String s, int size) {
        TextView v = new TextView(this);
        v.setText(s);
        v.setTextSize(size);
        v.setGravity(Gravity.CENTER);
        root.addView(v);
        return v;
    }

    private Button button(LinearLayout parent, String label, Runnable action) {
        Button b = new Button(this);
        b.setText(label);
        b.setOnClickListener(v -> action.run());
        boolean across = parent.getOrientation() == LinearLayout.HORIZONTAL;
        parent.addView(b, new LinearLayout.LayoutParams(across ? 0 : -1, -2, across ? 1 : 0));
        return b;
    }
}
