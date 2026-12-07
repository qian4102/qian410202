package com.zhangdawang.everyday;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** 原生侧权威数据：所有打卡以这里为准，WebView 与小组件都读它。 */
public final class DataStore {
    private static final String PREF = "workspace_store";
    private static final String KEY_DATA = "data_json";
    private static final String LS_KEY = "personal_workspace_v1";

    private DataStore() {}

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    /** 首次安装时把 assets 里的初始 JSON 灌入；之后只认 SharedPreferences。 */
    public static synchronized void init(Context c) {
        SharedPreferences p = prefs(c);
        if (p.getString(KEY_DATA, null) != null) return;
        try {
            BufferedReader r = new BufferedReader(
                    new InputStreamReader(c.getAssets().open("initial_data.json"), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
            r.close();
            p.edit().putString(KEY_DATA, sb.toString()).apply();
        } catch (Exception e) {
            // 兜底：最小可用结构
            p.edit().putString(KEY_DATA,
                    "{\"version\":2,\"checkin\":{\"habits\":[],\"records\":{}},\"meta\":{}}").apply();
        }
    }

    public static synchronized String getJson(Context c) {
        init(c);
        return prefs(c).getString(KEY_DATA, "{}");
    }

    public static synchronized void saveJson(Context c, String json) {
        prefs(c).edit().putString(KEY_DATA, json).apply();
    }

    public static String localStorageKey() { return LS_KEY; }

    public static String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
    }

    /** 打卡指定习惯（设为达成目标）。返回是否发生了修改。 */
    public static synchronized boolean checkin(Context c, String habitId) {
        try {
            JSONObject root = new JSONObject(getJson(c));
            JSONObject checkin = root.optJSONObject("checkin");
            if (checkin == null) return false;
            JSONArray habits = checkin.optJSONArray("habits");
            JSONObject records = checkin.optJSONObject("records");
            if (habits == null || records == null) return false;

            int goal = 1;
            boolean found = false;
            for (int i = 0; i < habits.length(); i++) {
                JSONObject h = habits.getJSONObject(i);
                if (habitId.equals(h.optString("id")) && !h.optBoolean("archived", false)) {
                    goal = Math.max(1, h.optInt("dailyGoal", 1));
                    found = true;
                    break;
                }
            }
            if (!found) return false;

            JSONObject perHabit = records.optJSONObject(habitId);
            if (perHabit == null) { perHabit = new JSONObject(); records.put(habitId, perHabit); }
            perHabit.put(today(), goal);
            saveJson(c, root.toString());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** 取消今日打卡（再点一次取消）。 */
    public static synchronized boolean undo(Context c, String habitId) {
        try {
            JSONObject root = new JSONObject(getJson(c));
            JSONObject records = root.optJSONObject("checkin").optJSONObject("records");
            JSONObject perHabit = records.optJSONObject(habitId);
            if (perHabit == null) return false;
            perHabit.remove(today());
            saveJson(c, root.toString());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** 小组件数据：习惯 id / 名称 / 图标 / 今日是否已完成。 */
    public static class Habit {
        public String id, name, icon;
        public boolean done;
    }

    public static Habit[] widgetHabits(Context c) {
        java.util.List<Habit> out = new java.util.ArrayList<>();
        try {
            JSONObject root = new JSONObject(getJson(c));
            JSONObject checkin = root.optJSONObject("checkin");
            if (checkin == null) return new Habit[0];
            JSONArray habits = checkin.optJSONArray("habits");
            JSONObject records = checkin.optJSONObject("records");
            if (habits == null) return new Habit[0];
            String t = today();
            for (int i = 0; i < habits.length(); i++) {
                JSONObject h = habits.getJSONObject(i);
                if (h.optBoolean("archived", false)) continue;
                Habit x = new Habit();
                x.id = h.optString("id");
                x.name = h.optString("name", "习惯");
                x.icon = h.optString("icon", "⭐");
                int goal = Math.max(1, h.optInt("dailyGoal", 1));
                JSONObject per = records == null ? null : records.optJSONObject(x.id);
                int cnt = 0;
                if (per != null) {
                    Object v = per.opt(t);
                    if (v instanceof Number) cnt = ((Number) v).intValue();
                    else if (v instanceof Boolean && (Boolean) v) cnt = 1;
                }
                x.done = cnt >= goal;
                out.add(x);
            }
        } catch (Exception ignored) {}
        return out.toArray(new Habit[0]);
    }

    public static String doneSummary(Context c) {
        Habit[] hs = widgetHabits(c);
        int done = 0;
        for (Habit h : hs) if (h.done) done++;
        return done + "/" + hs.length;
    }
}
