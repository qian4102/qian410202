package com.zhangdawang.everyday;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.widget.RemoteViews;

/** 桌面打卡小组件：列出习惯，点一下打卡，再点一下取消。 */
public class CheckinWidget extends AppWidgetProvider {

    public static final String ACTION_CHECKIN = "com.zhangdawang.everyday.CHECKIN";
    public static final String EXTRA_HABIT_ID = "habitId";
    private static final int MAX = 6; // 小组件最多显示 6 个习惯

    @Override
    public void onUpdate(Context c, AppWidgetManager mgr, int[] appWidgetIds) {
        for (int id : appWidgetIds) updateOne(c, mgr, id);
    }

    @Override
    public void onReceive(Context c, Intent intent) {
        super.onReceive(c, intent);
        if (ACTION_CHECKIN.equals(intent.getAction())) {
            String habitId = intent.getStringExtra(EXTRA_HABIT_ID);
            if (habitId != null) {
                DataStore.Habit[] hs = DataStore.widgetHabits(c);
                boolean isDone = false;
                for (DataStore.Habit h : hs) if (h.id.equals(habitId)) isDone = h.done;
                if (isDone) DataStore.undo(c, habitId);
                else DataStore.checkin(c, habitId);
            }
            refresh(c);
        }
    }

    private void updateOne(Context c, AppWidgetManager mgr, int widgetId) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_layout);
        v.setTextViewText(R.id.widget_summary, "今日 " + DataStore.doneSummary(c));

        v.removeAllViews(R.id.widget_list);
        DataStore.Habit[] habits = DataStore.widgetHabits(c);
        int n = Math.min(MAX, habits.length);
        if (n == 0) {
            RemoteViews empty = new RemoteViews(c.getPackageName(), R.layout.widget_item);
            empty.setTextViewText(R.id.item_text, "暂无习惯，去 App 添加");
            empty.setTextColor(R.id.item_text, Color.parseColor("#999999"));
            v.addView(R.id.widget_list, empty);
        }
        for (int i = 0; i < n; i++) {
            DataStore.Habit h = habits[i];
            RemoteViews row = new RemoteViews(c.getPackageName(), R.layout.widget_item);
            String label = h.icon + "  " + h.name + (h.done ? "   ✓" : "   ○");
            row.setTextViewText(R.id.item_text, label);
            row.setTextColor(R.id.item_text,
                    Color.parseColor(h.done ? "#7BA428" : "#333333"));
            row.setInt(R.id.item_text, "setBackgroundResource",
                    h.done ? R.drawable.item_done : R.drawable.item_todo);

            Intent click = new Intent(c, CheckinWidget.class);
            click.setAction(ACTION_CHECKIN);
            click.putExtra(EXTRA_HABIT_ID, h.id);
            PendingIntent pi = PendingIntent.getBroadcast(
                    c, h.id.hashCode(), click,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            row.setOnClickPendingIntent(R.id.item_text, pi);
            v.addView(R.id.widget_list, row);
        }

        // 标题点击打开 App
        Intent open = new Intent(c, MainActivity.class);
        PendingIntent openPi = PendingIntent.getActivity(
                c, 0, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        v.setOnClickPendingIntent(R.id.widget_title, openPi);

        mgr.updateAppWidget(widgetId, v);
    }

    /** 供外部（MainActivity）主动刷新小组件。 */
    public static void refresh(Context c) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(c);
        int[] ids = mgr.getAppWidgetIds(new ComponentName(c, CheckinWidget.class));
        if (ids.length > 0) new CheckinWidget().onUpdate(c, mgr, ids);
    }
}
