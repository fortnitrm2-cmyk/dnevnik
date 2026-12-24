package ru.dnevnik;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;

public class GameActivity extends Activity {
    private static final String[] NAME = {"Перо", "Капелька", "Чернила", "Тучка", "Удача", "Гроза", "Комбо", "Океан"};
    private static final String[] INFO = {"+1 за нажатие", "+1 капля/сек", "+3 за нажатие", "+5 капель/сек", "шанс ×10", "пассивный доход ×2", "сила нажатия ×2", "весь доход ×3"};
    private static final int[] COST = {15, 50, 100, 400, 600, 2500, 3000, 25000};
    private static final int[] MAX = {10, 10, 10, 10, 5, 3, 3, 1};
    private static final int[][] TIERS = {{0}, {1, 2}, {3, 4}, {5, 6}, {7}};
    private static final int[][] NEED = {{}, {0}, {0}, {1}, {2}, {3}, {4}, {5, 6}};
    private static final int BG = Color.rgb(15, 20, 42), CARD = Color.rgb(29, 38, 70);
    private static final int PURPLE = Color.rgb(133, 94, 245), GOLD = Color.rgb(255, 195, 75);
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
    private double multiplier() { return lv(7) > 0 ? 3 : 1; }
    private double passive() { return (lv(1) + 5 * lv(3)) * Math.pow(2, lv(5)) * multiplier(); }
    private double tap() { return (1 + lv(0) + 3 * lv(2)) * Math.pow(2, lv(6)) * multiplier(); }

    private void add(double n) {
        try {
            g.put("drops", Math.max(0, drops() + n)).put("t", System.currentTimeMillis());
            db.put("clicker", g);
        } catch (JSONException ignored) { }
        Store.save(this, db);
        if (total != null) total.setText("💧 " + String.format(Locale.US, "%.0f", drops()));
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius * getResources().getDisplayMetrics().density);
        return d;
    }

    private void screen(String title) {
        timer.removeCallbacksAndMessages(null);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(18, 18, 18, 24);
        root.setBackgroundColor(BG);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(root);
        setContentView(scroll);
        total = text(root, title, 27, Color.WHITE, true);
        total.setPadding(0, 8, 0, 14);
    }

    private LinearLayout panel(LinearLayout parent) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(16, 14, 16, 14);
        box.setBackground(shape(CARD, 18));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 8, 0, 8);
        parent.addView(box, lp);
        return box;
    }

    private TextView text(LinearLayout parent, String value, int size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        v.setPadding(2, 5, 2, 5);
        parent.addView(v);
        return v;
    }

    private Button button(LinearLayout parent, String label, Runnable action) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        b.setTextSize(14);
        b.setBackground(shape(PURPLE, 14));
        b.setPadding(8, 8, 8, 8);
        b.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(3, 5, 3, 5);
        parent.addView(b, lp);
        return b;
    }

    private void clicker() {
        playing = false;
        screen("📖 Игровой дневник");
        LinearLayout wallet = panel(root);
        total = text(wallet, "💧 " + String.format(Locale.US, "%.0f", drops()), 30, GOLD, true);
        text(wallet, "За нажатие: " + (long) tap() + "   •   В секунду: " + (long) passive(), 14, Color.WHITE, false);
        Button tapButton = button(wallet, "💧   СОБРАТЬ КАПЛЮ", () -> {
            boolean crit = rnd.nextInt(100) < 5 * lv(4);
            add(tap() * (crit ? 10 : 1));
            if (crit) Toast.makeText(this, "Критическое нажатие! ×10", Toast.LENGTH_SHORT).show();
        });
        tapButton.setTextSize(20);
        tapButton.setMinHeight(76);

        LinearLayout tree = panel(root);
        text(tree, "🌱 Дерево улучшений", 21, Color.WHITE, true);
        text(tree, "Открывай ветки и усиливай свой дневник", 13, 0xFFB9C4E8, false);
        for (int tier = 0; tier < TIERS.length; tier++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            tree.addView(row);
            for (int index : TIERS[tier]) {
                node(row, index);
            }
        }

        LinearLayout games = panel(root);
        text(games, "🎮 Мини-игры", 21, Color.WHITE, true);
        text(games, "Зарабатывай капли и ставь рекорды", 13, 0xFFB9C4E8, false);
        button(games, "🎯 Поймай каплю", this::catchGame);
        button(games, "🧠 Быстрый счёт", this::mathGame);
        button(games, "🃏 Найди пары", this::memoryGame);
        button(games, "🔤 Собери слово", this::wordGame);
        button(root, "← Вернуться в дневник", this::leaveGame);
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
        String state = !open ? "🔒 Сначала предыдущая ветка" : lv(i) >= MAX[i] ? "✓ Максимум" : price + " 💧";
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(9, 9, 9, 9);
        card.setBackground(shape(open ? 0xFF39466F : 0xFF252D4A, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1);
        lp.setMargins(3, 5, 3, 5);
        row.addView(card, lp);
        text(card, NAME[i] + "  " + lv(i) + "/" + MAX[i], 14, Color.WHITE, true);
        text(card, INFO[i], 12, 0xFFE0E5F7, false);
        Button buy = new Button(this);
        buy.setText(state);
        buy.setTextSize(11);
        buy.setAllCaps(false);
        buy.setTextColor(Color.WHITE);
        buy.setBackground(shape(open ? PURPLE : 0xFF555B70, 10));
        buy.setEnabled(open && lv(i) < MAX[i]);
        card.addView(buy, new LinearLayout.LayoutParams(-1, -2));
        buy.setOnClickListener(v -> {
            if (drops() < price) {
                Toast.makeText(this, "Пока не хватает капель", Toast.LENGTH_SHORT).show();
                return;
            }
            try { g.put("u" + i, lv(i) + 1); } catch (JSONException ignored) { }
            add(-price);
            clicker();
        });
    }

    private void catchGame() {
        playing = true;
        screen("🎯 Поймай каплю");
        LinearLayout info = panel(root);
        text(info, "Лови капли 20 секунд. Каждая пойманная капля — очко.", 15, Color.WHITE, false);
        FrameLayout field = new FrameLayout(this);
        field.setBackground(shape(0xFF252F55, 18));
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, 430);
        fp.setMargins(0, 8, 0, 8);
        root.addView(field, fp);
        Button drop = new Button(this);
        drop.setText("💧");
        drop.setTextSize(28);
        drop.setBackground(shape(0xFF3F65B8, 50));
        FrameLayout.LayoutParams dp = new FrameLayout.LayoutParams(90, 90);
        dp.leftMargin = 20; dp.topMargin = 20;
        field.addView(drop, dp);
        int[] score = {0};
        drop.setOnClickListener(v -> {
            total.setText("Поймано: " + ++score[0]);
            drop.setX(rnd.nextInt(Math.max(1, field.getWidth() - 100)));
            drop.setY(rnd.nextInt(Math.max(1, field.getHeight() - 100)));
        });
        timer.postDelayed(() -> finishGame("catch", score[0]), 20000);
    }

    private void mathGame() {
        playing = true;
        screen("🧠 Быстрый счёт");
        LinearLayout box = panel(root);
        text(box, "Решай примеры за 30 секунд. За верный ответ +1 очко.", 14, Color.WHITE, false);
        TextView task = text(box, "", 34, GOLD, true);
        Button[] answers = new Button[4];
        for (int i = 0; i < 4; i++) answers[i] = button(box, "", () -> { });
        int[] score = {0};
        timer.postDelayed(() -> finishGame("math", score[0]), 30000);
        question(task, answers, score);
    }

    private void question(TextView task, Button[] answers, int[] score) {
        int a = 2 + rnd.nextInt(11), b = 2 + rnd.nextInt(11), right = rnd.nextInt(4);
        task.setText(a + " × " + b);
        for (int i = 0; i < 4; i++) {
            final boolean ok = i == right;
            answers[i].setText(String.valueOf(a * b + (i - right) * a));
            answers[i].setOnClickListener(v -> {
                score[0] = Math.max(0, score[0] + (ok ? 1 : -1));
                total.setText("Очки: " + score[0]);
                question(task, answers, score);
            });
        }
    }

    private void memoryGame() {
        playing = true;
        screen("🃏 Найди пары");
        LinearLayout box = panel(root);
        text(box, "Открой все четыре пары. Чем меньше ходов, тем лучше!", 14, Color.WHITE, false);
        String[] faces = {"📚", "⭐", "✏️", "🎒", "📚", "⭐", "✏️", "🎒"};
        for (int i = faces.length - 1; i > 0; i--) {
            int j = rnd.nextInt(i + 1);
            String tmp = faces[i]; faces[i] = faces[j]; faces[j] = tmp;
        }
        Button[] cards = new Button[8];
        boolean[] matched = new boolean[8];
        int[] first = {-1}, pairs = {0}, moves = {0};
        boolean[] lock = {false};
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        box.addView(grid);
        for (int r = 0; r < 2; r++) {
            LinearLayout line = new LinearLayout(this);
            grid.addView(line);
            for (int c = 0; c < 4; c++) {
                final int idx = r * 4 + c;
                Button card = new Button(this);
                card.setText("?");
                card.setTextSize(22);
                card.setTextColor(Color.WHITE);
                card.setAllCaps(false);
                card.setBackground(shape(0xFF53618E, 12));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 78, 1);
                lp.setMargins(3, 3, 3, 3);
                line.addView(card, lp);
                cards[idx] = card;
                card.setOnClickListener(v -> {
                    if (lock[0] || matched[idx] || idx == first[0]) return;
                    card.setText(faces[idx]);
                    if (first[0] < 0) { first[0] = idx; return; }
                    moves[0]++;
                    int previous = first[0];
                    if (faces[previous].equals(faces[idx])) {
                        matched[previous] = matched[idx] = true;
                        cards[previous].setEnabled(false);
                        card.setEnabled(false);
                        pairs[0]++;
                        first[0] = -1;
                        total.setText("Пары: " + pairs[0] + "/4 · Ходы: " + moves[0]);
                        if (pairs[0] == 4) finishGame("pairs", Math.max(1, 40 - moves[0]));
                    } else {
                        lock[0] = true;
                        timer.postDelayed(() -> {
                            cards[previous].setText("?");
                            card.setText("?");
                            first[0] = -1;
                            lock[0] = false;
                        }, 650);
                    }
                });
            }
        }
        total.setText("Пары: 0/4 · Ходы: 0");
    }

    private void wordGame() {
        playing = true;
        screen("🔤 Собери слово");
        LinearLayout box = panel(root);
        text(box, "Расставь буквы правильно. Пять слов — пять попыток.", 14, Color.WHITE, false);
        TextView scrambled = text(box, "", 30, GOLD, true);
        EditText answer = new EditText(this);
        answer.setSingleLine(true);
        answer.setHint("Твоё слово");
        answer.setTextColor(Color.WHITE);
        answer.setHintTextColor(0xFFB9C4E8);
        box.addView(answer);
        Button check = button(box, "Проверить", () -> { });
        String[] words = {"ШКОЛА", "КНИГА", "ТЕТРАДЬ", "УРОК", "ПЕНАЛ", "ЗАДАЧА"};
        int[] round = {0}, score = {0};
        String[] current = {""};
        Runnable next = () -> {
            current[0] = words[rnd.nextInt(words.length)];
            scrambled.setText(shuffleWord(current[0]));
            answer.setText("");
            total.setText("Слово " + (round[0] + 1) + "/5 · Очки: " + score[0]);
        };
        check.setOnClickListener(v -> {
            if (answer.getText().toString().trim().equalsIgnoreCase(current[0])) {
                score[0]++;
                Toast.makeText(this, "Верно!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Правильный ответ: " + current[0], Toast.LENGTH_SHORT).show();
            }
            round[0]++;
            if (round[0] >= 5) finishGame("words", score[0]);
            else next.run();
        });
        next.run();
    }

    private String shuffleWord(String word) {
        char[] chars = word.toCharArray();
        String result = word;
        for (int tries = 0; tries < 8 && result.equals(word); tries++) {
            for (int i = chars.length - 1; i > 0; i--) {
                int j = rnd.nextInt(i + 1);
                char tmp = chars[i]; chars[i] = chars[j]; chars[j] = tmp;
            }
            result = new String(chars);
        }
        return result;
    }

    private void finishGame(String key, int score) {
        timer.removeCallbacksAndMessages(null);
        int best = Math.max(score, g.optInt(key));
        try { g.put(key, best); } catch (JSONException ignored) { }
        int reward = Math.max(0, score) * 10;
        add(reward);
        playing = true;
        screen("🏆 Игра окончена");
        LinearLayout result = panel(root);
        text(result, "Результат: " + score, 25, GOLD, true);
        text(result, "Рекорд: " + best, 18, Color.WHITE, true);
        text(result, "Награда: +" + reward + " 💧", 16, 0xFFB9C4E8, false);
        button(root, "Ещё раз / к улучшениям", this::clicker);
    }

    private void leaveGame() {
        timer.removeCallbacksAndMessages(null);
        add(0);
        super.finish();
    }
}
