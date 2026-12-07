package com.zhangdawang.everyday;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** 原生侧权威数据：所有打卡 / 待办以这里为准，WebView 与小组件都读它。 */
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
            p.edit().putString(KEY_DATA,
                    "{\"version\":2,\"checkin\":{\"habits\":[],\"records\":{}},\"todo\":{\"items\":[]},\"meta\":{}}").apply();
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

    /* ---------------- 习惯打卡 ---------------- */

    /** 打卡指定习惯（设为达成目标）。 */
    public static synchronized boolean checkin(Context c, String habitId) {
        try {
            JSONObject root = new JSONObject(getJson(c));
            JSONObject checkin = root.optJSONObject("checkin");
            if (checkin == null) return false;
            JSONArray habits = checkin.optJSONArray("habits");
            JSONObject records = checkin.optJSONObject("records");
            if (habits == null || records == null) return false;
            int goal = 1; boolean found = false;
            for (int i = 0; i < habits.length(); i++) {
                JSONObject h = habits.getJSONObject(i);
                if (habitId.equals(h.optString("id")) && !h.optBoolean("archived", false)) {
                    goal = Math.max(1, h.optInt("dailyGoal", 1)); found = true; break;
                }
            }
            if (!found) return false;
            JSONObject perHabit = records.optJSONObject(habitId);
            if (perHabit == null) { perHabit = new JSONObject(); records.put(habitId, perHabit); }
            perHabit.put(today(), goal);
            saveJson(c, root.toString());
            return true;
        } catch (Exception e) { return false; }
    }

    /** 取消今日打卡。 */
    public static synchronized boolean undo(Context c, String habitId) {
        try {
            JSONObject root = new JSONObject(getJson(c));
            JSONObject records = root.optJSONObject("checkin").optJSONObject("records");
            JSONObject perHabit = records == null ? null : records.optJSONObject(habitId);
            if (perHabit == null) return false;
            perHabit.remove(today());
            saveJson(c, root.toString());
            return true;
        } catch (Exception e) { return false; }
    }

    public static class Habit {
        public String id, name, icon;
        public int count, goal;
        public boolean done;
    }

    public static Habit[] widgetHabits(Context c) {
        List<Habit> out = new ArrayList<>();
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
                x.goal = Math.max(1, h.optInt("dailyGoal", 1));
                JSONObject per = records == null ? null : records.optJSONObject(x.id);
                int cnt = 0;
                if (per != null) {
                    Object v = per.opt(t);
                    if (v instanceof Number) cnt = ((Number) v).intValue();
                    else if (v instanceof Boolean && (Boolean) v) cnt = 1;
                }
                x.count = cnt;
                x.done = cnt >= x.goal;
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

    /* ---------------- 待办事项 ---------------- */

    /** 四象限顺序：立即做 → 计划做 → 委派 → 稍后做 */
    public static final String[] QUAD_IDS = {"do", "plan", "delegate", "later"};
    public static final String[] QUAD_MARKS = {"●", "◆", "▲", "■"};

    public static class Todo {
        public String id, text, quad;
        public String mark;
    }

    /** 返回全部未完成待办，按四象限顺序、再按创建时间排序。 */
    public static Todo[] widgetTodos(Context c) {
        List<Todo> out = new ArrayList<>();
        try {
            JSONObject root = new JSONObject(getJson(c));
            JSONObject todo = root.optJSONObject("todo");
            if (todo == null) return new Todo[0];
            JSONArray items = todo.optJSONArray("items");
            if (items == null) return new Todo[0];
            List<JSONObject> pending = new ArrayList<>();
            for (int i = 0; i < items.length(); i++) {
                JSONObject x = items.getJSONObject(i);
                if (x.optBoolean("done", false)) continue;
                pending.add(x);
            }
            pending.sort((a, b) -> {
                int ai = idx(a.optString("quad")), bi = idx(b.optString("quad"));
                if (ai != bi) return ai - bi;
                return Long.compare(a.optLong("createdAt"), b.optLong("createdAt"));
            });
            for (JSONObject x : pending) {
                Todo t = new Todo();
                t.id = x.optString("id");
                t.text = x.optString("text", "待办");
                t.quad = x.optString("quad", "do");
                t.mark = QUAD_MARKS[Math.max(0, idx(t.quad))];
                out.add(t);
            }
        } catch (Exception ignored) {}
        return out.toArray(new Todo[0]);
    }

    private static int idx(String quad) {
        for (int i = 0; i < QUAD_IDS.length; i++) if (QUAD_IDS[i].equals(quad)) return i;
        return 99;
    }

    /** 完成一条待办（小组件点击）：标记 done=true，网页打开时会读到最新状态。 */
    public static synchronized boolean completeTodo(Context c, String todoId) {
        try {
            JSONObject root = new JSONObject(getJson(c));
            JSONArray items = root.optJSONObject("todo").optJSONArray("items");
            if (items == null) return false;
            for (int i = 0; i < items.length(); i++) {
                JSONObject x = items.getJSONObject(i);
                if (todoId.equals(x.optString("id"))) {
                    x.put("done", true);
                    x.put("doneAt", System.currentTimeMillis());
                    saveJson(c, root.toString());
                    return true;
                }
            }
            return false;
        } catch (Exception e) { return false; }
    }
}
