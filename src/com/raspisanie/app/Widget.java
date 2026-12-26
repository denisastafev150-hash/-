package com.raspisanie.app;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.widget.RemoteViews;
import org.json.*;
import java.util.*;

public class Widget extends AppWidgetProvider {
    public static class Big extends Widget {}

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) { refresh(c); }

    @Override public void onReceive(Context c, Intent i) {
        super.onReceive(c, i);
        if ("refresh".equals(i.getAction())) refresh(c);
    }

    static void refresh(Context c) {
        Calendar cal = Calendar.getInstance();
        int day = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7;
        int now = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);
        JSONArray a = null;
        try { a = new JSONObject(c.getSharedPreferences("MainActivity", 0).getString("data", "{}")).optJSONArray(String.valueOf(day)); }
        catch (JSONException e) {}
        if (a == null) a = new JSONArray();

        String small = null, big = "";
        int next = 24 * 60; // когда обновиться в следующий раз
        for (int i = 0; i < a.length(); i++) {
            JSONObject l = a.optJSONObject(i);
            int s = l.optInt("s"), e = l.optInt("e");
            String n = l.optString("n");
            if (s > now) next = Math.min(next, s);
            if (e > now) next = Math.min(next, e);
            if (small == null && e > now)
                small = n + "\n" + (s <= now ? "идёт до " + clock(e) : "начнётся в " + clock(s));
            big += (e <= now ? "✓ " : s <= now ? "▶ " : "• ") + clock(s) + "–" + clock(e) + "  " + n + "\n";
        }
        if (small == null) small = a.length() == 0 ? "Сегодня уроков нет" : "Уроки закончились";
        if (big.isEmpty()) big = "Сегодня уроков нет";

        String title = MainActivity.DAYS[day] + ", расписание";
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        PendingIntent open = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        int count = 0;
        for (Class<?> type : new Class<?>[]{Widget.class, Big.class}) {
            int[] ids = m.getAppWidgetIds(new ComponentName(c, type));
            if (ids.length == 0) continue;
            count += ids.length;
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
            v.setTextViewText(R.id.title, title);
            v.setTextViewText(R.id.body, type == Big.class ? big : small);
            v.setOnClickPendingIntent(R.id.root, open);
            m.updateAppWidget(ids, v);
        }
        if (count == 0) return;
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, next);
        cal.set(Calendar.SECOND, 1);
        PendingIntent again = PendingIntent.getBroadcast(c, 0, new Intent(c, Widget.class).setAction("refresh"),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).set(AlarmManager.RTC, cal.getTimeInMillis(), again);
    }

    static String clock(int m) { return String.format(Locale.US, "%02d:%02d", m / 60, m % 60); }
}
