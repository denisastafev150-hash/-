package com.raspisanie.app;

import android.app.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import org.json.*;
import java.util.*;

public class MainActivity extends Activity {
    static final String[] DAYS = {"Пн","Вт","Ср","Чт","Пт","Сб","Вс"};
    static final int GREEN = 0xFFC4A0EF, BG = 0xFF19151F, INK = Color.WHITE, DARK = 0xFF35194F, KEY = 0x1FFFFFFF, LINE = 0x99FFFFFF;
    final android.os.Handler timer = new android.os.Handler();
    final Runnable tick = new Runnable() { public void run() { show(); timer.postDelayed(this, 15000); } };
    JSONObject data;
    int day;
    LinearLayout list, tabs;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        try { data = new JSONObject(getPreferences(0).getString("data", "{}")); }
        catch (JSONException e) { data = new JSONObject(); }
        day = (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) + 5) % 7;
        if (b != null) day = b.getInt("day", day);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(Color.BLACK);

        LinearLayout root = column();
        GradientDrawable glow = new GradientDrawable();
        glow.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        glow.setColors(new int[]{0xFF9674BE, 0xFF3D2F52, BG});
        glow.setGradientCenter(0.5f, 0.2f);
        glow.setGradientRadius(dp(420));
        root.setBackground(glow);
        TextView title = text("Расписание уроков", 24, Color.WHITE);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(dp(20), dp(24), dp(20), dp(14));
        tabs = new LinearLayout(this);
        tabs.setPadding(dp(5), 0, dp(5), dp(4));
        LinearLayout head = column();
        head.addView(title);
        head.addView(tabs);
        root.addView(head);
        list = column();
        list.setPadding(dp(12), dp(12), dp(12), dp(12));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        Button add = new Button(this);
        add.setText("+  Добавить урок");
        add.setAllCaps(false);
        add.setTextSize(18);
        add.setTextColor(Color.WHITE);
        add.setTypeface(Typeface.DEFAULT_BOLD);
        add.setStateListAnimator(null);
        add.setBackground(round(KEY, 28));
        add.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { edit(-1); }
        });
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(-1, dp(56));
        ap.setMargins(dp(16), dp(8), dp(16), dp(16));
        root.addView(add, ap);
        setContentView(root);
    }

    @Override protected void onResume() { super.onResume(); tick.run(); Widget.refresh(this); }
    @Override protected void onPause() { super.onPause(); timer.removeCallbacks(tick); }

    @Override protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putInt("day", day);
    }

    JSONArray lessons() {
        JSONArray a = data.optJSONArray(String.valueOf(day));
        return a == null ? new JSONArray() : a;
    }

    void show() {
        tabs.removeAllViews();
        for (int i = 0; i < 7; i++) {
            final int d = i;
            TextView t = text(DAYS[i], 16, i == day ? DARK : Color.WHITE);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, dp(12), 0, dp(12));
            t.setTypeface(Typeface.DEFAULT_BOLD);
            t.setBackground(round(i == day ? GREEN : KEY, 12));
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { day = d; show(); }
            });
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, -2, 1);
            tp.setMargins(dp(3), 0, dp(3), 0);
            tabs.addView(t, tp);
        }
        list.removeAllViews();
        JSONArray a = lessons();
        if (a.length() == 0) {
            TextView empty = text("\uD83D\uDCDA\n\nУроков пока нет.\nНажмите «Добавить урок».", 18, INK);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(64), 0, 0);
            list.addView(empty);
        }
        Calendar c = Calendar.getInstance();
        boolean today = day == (c.get(Calendar.DAY_OF_WEEK) + 5) % 7;
        int now = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);
        boolean nextShown = false;
        for (int i = 0; i < a.length(); i++) {
            final int n = i;
            JSONObject l = a.optJSONObject(i);
            int from = l.optInt("s"), to = l.optInt("e"), color = GREEN;
            boolean current = today && now >= from && now < to;
            boolean past = today && now >= to;
            String status = (to - from) + " мин";
            if (current) status = "Идёт сейчас, осталось " + (to - now) + " мин";
            else if (today && from > now && !nextShown) { status = "Следующий, через " + (from - now) + " мин"; nextShown = true; }
            else if (past) status = "Закончился";

            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(round(current ? color : KEY, 16));
            row.setPadding(dp(14), dp(14), dp(14), dp(14));
            
            row.setAlpha(past ? 0.55f : 1f);
            TextView num = text(String.valueOf(i + 1), 18, DARK);
            num.setGravity(Gravity.CENTER);
            num.setTypeface(Typeface.DEFAULT_BOLD);
            num.setBackground(flower(current ? DARK : color));
            row.addView(num, new LinearLayout.LayoutParams(dp(44), dp(44)));
            LinearLayout info = column();
            info.setPadding(dp(14), 0, 0, 0);
            TextView name = text(l.optString("n"), 19, current ? DARK : INK);
            name.setTypeface(Typeface.DEFAULT_BOLD);
            info.addView(name);
            info.addView(text(clock(from) + " – " + clock(to), 17, current ? Color.WHITE : color));
            info.addView(text(status, 13, current ? DARK : 0xFFD5CCE2));
            row.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { edit(n); }
            });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
            p.bottomMargin = dp(10);
            list.addView(row, p);
        }
    }

    // фигурный значок, как боковые кнопки клавиатуры
    Drawable flower(final int color) {
        return new Drawable() {
            public void draw(Canvas c) {
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setColor(color);
                float x = getBounds().exactCenterX(), y = getBounds().exactCenterY(), r = getBounds().width() / 2f;
                c.drawCircle(x, y, r * 0.82f, p);
                for (int k = 0; k < 8; k++) {
                    double q = k * Math.PI / 4;
                    c.drawCircle(x + (float) Math.cos(q) * r * 0.68f, y + (float) Math.sin(q) * r * 0.68f, r * 0.32f, p);
                }
            }
            public void setAlpha(int a) {}
            public void setColorFilter(ColorFilter f) {}
            public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        };
    }

    GradientDrawable round(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radius));
        if (color == KEY) g.setStroke(dp(1), LINE);
        return g;
    }

    void edit(final int index) {
        JSONArray a = lessons();
        JSONObject old = index < 0 ? null : a.optJSONObject(index);
        // новый урок начинается через 10 минут после предыдущего
        int start = 8 * 60 + 30;
        if (a.length() > 0) start = Math.min(a.optJSONObject(a.length() - 1).optInt("e") + 10, 23 * 60);
        final int[] t = {start, Math.min(start + 45, 23 * 60 + 59)};
        if (old != null) { t[0] = old.optInt("s"); t[1] = old.optInt("e"); }

        LinearLayout box = column();
        box.setPadding(dp(20), dp(8), dp(20), 0);
        final EditText name = new EditText(this);
        name.setHint("Название урока");
        name.setSingleLine(true);
        if (old != null) name.setText(old.optString("n"));
        box.addView(name);
        box.addView(timeButton("Начало: ", t, 0));
        box.addView(timeButton("Конец: ", t, 1));

        AlertDialog.Builder db = new AlertDialog.Builder(this)
            .setTitle(DAYS[day] + (index < 0 ? ": новый урок" : ": изменить урок"))
            .setView(box)
            .setPositiveButton("Сохранить", null)
            .setNegativeButton("Отмена", null);
        if (index >= 0) db.setNeutralButton("Удалить", new android.content.DialogInterface.OnClickListener() {
            public void onClick(android.content.DialogInterface d, int w) { store(index, null); }
        });
        final AlertDialog dialog = db.create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (t[1] <= t[0]) { toast("Конец должен быть позже начала"); return; }
                String n = name.getText().toString().trim();
                JSONObject l = new JSONObject();
                try { l.put("n", n.isEmpty() ? "Урок" : n).put("s", t[0]).put("e", t[1]); }
                catch (JSONException e) { return; }
                store(index, l);
                dialog.dismiss();
            }
        });
    }

    Button timeButton(final String label, final int[] t, final int i) {
        final Button b = new Button(this);
        b.setText(label + clock(t[i]));
        b.setAllCaps(false);
        b.setTextSize(18);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setStateListAnimator(null);
        b.setBackground(round(KEY, 14));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, dp(52));
        bp.topMargin = dp(10);
        b.setLayoutParams(bp);
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                new TimePickerDialog(MainActivity.this, new TimePickerDialog.OnTimeSetListener() {
                    public void onTimeSet(TimePicker p, int h, int m) {
                        t[i] = h * 60 + m;
                        b.setText(label + clock(t[i]));
                    }
                }, t[i] / 60, t[i] % 60, true).show();
            }
        });
        return b;
    }

    // заменяет, добавляет (index < 0) или удаляет (lesson == null) и сохраняет
    void store(int index, JSONObject lesson) {
        JSONArray a = lessons();
        List<JSONObject> items = new ArrayList<JSONObject>();
        for (int i = 0; i < a.length(); i++) if (i != index) items.add(a.optJSONObject(i));
        if (lesson != null) items.add(lesson);
        Collections.sort(items, new Comparator<JSONObject>() {
            public int compare(JSONObject x, JSONObject y) { return x.optInt("s") - y.optInt("s"); }
        });
        try { data.put(String.valueOf(day), new JSONArray(items)); }
        catch (JSONException e) { toast("Не удалось сохранить"); return; }
        getPreferences(0).edit().putString("data", data.toString()).apply();
        Widget.refresh(this);
        show();
    }

    String clock(int m) { return String.format(Locale.US, "%02d:%02d", m / 60, m % 60); }
    int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
    LinearLayout column() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    TextView text(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(color);
        return t;
    }
}
