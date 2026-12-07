package com.zhangdawang.everyday;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.widget.RemoteViews;

/** 小组件公共渲染：紧凑格子 / 待办列表，配色沿用工作台绿米色系。 */
final class WidgetHelper {
    static final String ACTION_CHECKIN = "com.zhangdawang.everyday.CHECKIN";
    static final String ACTION_TODO = "com.zhangdawang.everyday.TODO_DONE";
    static final String EXTRA_ID = "itemId";

    private static final String C_TITLE = "#4A5D1A";
    private static final String C_DONE = "#5C7A1E";
    private static final String C_TEXT = "#3A4A20";
    private static final String C_SUB = "#8A9A70";

    private WidgetHelper() {}

    /** 刷新全部四个组件（打卡 2x2 / 2x3，待办 2x2 / 2x3）。 */
    static void refreshAll(Context c) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(c);
        Class<?>[] ps = {CheckinWidget2x2.class, CheckinWidget2x3.class,
                TodoWidget2x2.class, TodoWidget2x3.class};
        for (Class<?> p : ps) {
            int[] ids = mgr.getAppWidgetIds(new ComponentName(c, p));
            if (ids.length == 0) continue;
            if (p == CheckinWidget2x2.class) updateCheckin(c, mgr, ids, 4, CheckinWidget2x2.class);
            else if (p == CheckinWidget2x3.class) updateCheckin(c, mgr, ids, 6, CheckinWidget2x3.class);
            else if (p == TodoWidget2x2.class) updateTodo(c, mgr, ids, 3, TodoWidget2x2.class);
            else updateTodo(c, mgr, ids, 6, TodoWidget2x3.class);
        }
    }

    /** 打卡格子：每行 2 格，maxCells 决定行数；图标/名称/进度/勾号同格显示。 */
    static void updateCheckin(Context c, AppWidgetManager mgr, int[] ids, int maxCells, Class<?> provider) {
        DataStore.Habit[] habits = DataStore.widgetHabits(c);
        int n = Math.min(maxCells, habits.length);
        for (int widgetId : ids) {
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_grid_layout);
            v.setTextViewText(R.id.widget_title, "🌿 今日打卡");
            v.setTextViewText(R.id.widget_summary, DataStore.doneSummary(c));
            v.setTextColor(R.id.widget_summary, Color.parseColor(C_DONE));
            v.removeAllViews(R.id.widget_grid);

            if (n == 0) {
                RemoteViews row = new RemoteViews(c.getPackageName(), R.layout.widget_checkin_row);
                RemoteViews cell = new RemoteViews(c.getPackageName(), R.layout.widget_habit_cell);
                cell.setTextViewText(R.id.cell_icon, "📝");
                cell.setTextViewText(R.id.cell_name, "暂无习惯");
                cell.setTextViewText(R.id.cell_count, "去 App 添加");
                cell.setTextViewText(R.id.cell_mark, "");
                cell.setInt(R.id.cell_root, "setBackgroundResource", R.drawable.cell_todo);
                cell.setTextColor(R.id.cell_name, Color.parseColor(C_SUB));
                row.addView(R.id.row, cell);
                v.addView(R.id.widget_grid, row);
            } else {
                for (int r = 0; r < (n + 1) / 2; r++) {
                    RemoteViews row = new RemoteViews(c.getPackageName(), R.layout.widget_checkin_row);
                    for (int col = 0; col < 2; col++) {
                        int i = r * 2 + col;
                        RemoteViews cell = new RemoteViews(c.getPackageName(), R.layout.widget_habit_cell);
                        if (i < n) {
                            DataStore.Habit h = habits[i];
                            cell.setTextViewText(R.id.cell_icon, safeIcon(h.icon));
                            cell.setTextViewText(R.id.cell_name, h.name);
                            cell.setTextViewText(R.id.cell_count, h.count + "/" + h.goal);
                            cell.setTextViewText(R.id.cell_mark, h.done ? "✓" : "+");
                            cell.setTextColor(R.id.cell_name, Color.parseColor(h.done ? C_DONE : C_TEXT));
                            cell.setTextColor(R.id.cell_count, Color.parseColor(h.done ? C_DONE : C_SUB));
                            cell.setTextColor(R.id.cell_mark, Color.parseColor(h.done ? C_DONE : C_SUB));
                            cell.setInt(R.id.cell_root, "setBackgroundResource",
                                    h.done ? R.drawable.cell_done : R.drawable.cell_todo);

                            Intent click = new Intent(c, provider);
                            click.setAction(ACTION_CHECKIN);
                            click.putExtra(EXTRA_ID, h.id);
                            cell.setOnClickPendingIntent(R.id.cell_root, PendingIntent.getBroadcast(
                                    c, h.id.hashCode() & 0x7fffffff, click,
                                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
                        } else {
                            cell.setTextViewText(R.id.cell_icon, "");
                            cell.setTextViewText(R.id.cell_name, "");
                            cell.setTextViewText(R.id.cell_count, "");
                            cell.setTextViewText(R.id.cell_mark, "");
                            cell.setInt(R.id.cell_root, "setBackgroundResource", R.drawable.cell_blank);
                        }
                        row.addView(R.id.row, cell);
                    }
                    v.addView(R.id.widget_grid, row);
                }
            }
            setOpenApp(c, v, R.id.widget_title);
            mgr.updateAppWidget(widgetId, v);
        }
    }

    /** 待办列表：每行一条，四象限顺序；点一下完成即消失。 */
    static void updateTodo(Context c, AppWidgetManager mgr, int[] ids, int maxRows, Class<?> provider) {
        DataStore.Todo[] todos = DataStore.widgetTodos(c);
        int n = Math.min(maxRows, todos.length);
        for (int widgetId : ids) {
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_todo_layout);
            v.setTextViewText(R.id.todo_title, "📝 待办");
            v.setTextViewText(R.id.todo_summary, String.valueOf(todos.length));
            v.setTextColor(R.id.todo_summary, Color.parseColor(C_DONE));
            v.removeAllViews(R.id.todo_list);

            if (n == 0) {
                RemoteViews row = new RemoteViews(c.getPackageName(), R.layout.widget_todo_row);
                row.setTextViewText(R.id.todo_mark, "✓");
                row.setTextViewText(R.id.todo_text, "全部完成啦");
                row.setTextColor(R.id.todo_text, Color.parseColor(C_DONE));
                row.setInt(R.id.todo_row_root, "setBackgroundResource", R.drawable.cell_done);
                v.addView(R.id.todo_list, row);
            } else {
                for (int i = 0; i < n; i++) {
                    DataStore.Todo t = todos[i];
                    RemoteViews row = new RemoteViews(c.getPackageName(), R.layout.widget_todo_row);
                    row.setTextViewText(R.id.todo_mark, t.mark);
                    row.setTextViewText(R.id.todo_text, t.text);
                    row.setTextColor(R.id.todo_mark, Color.parseColor(quadColor(t.quad)));
                    row.setTextColor(R.id.todo_text, Color.parseColor(C_TEXT));
                    row.setInt(R.id.todo_row_root, "setBackgroundResource", R.drawable.cell_todo);

                    Intent click = new Intent(c, provider);
                    click.setAction(ACTION_TODO);
                    click.putExtra(EXTRA_ID, t.id);
                    row.setOnClickPendingIntent(R.id.todo_row_root, PendingIntent.getBroadcast(
                            c, t.id.hashCode() & 0x7fffffff, click,
                            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
                    v.addView(R.id.todo_list, row);
                }
                if (todos.length > n) {
                    RemoteViews more = new RemoteViews(c.getPackageName(), R.layout.widget_todo_row);
                    more.setTextViewText(R.id.todo_mark, "");
                    more.setTextViewText(R.id.todo_text, "还有 " + (todos.length - n) + " 条…");
                    more.setTextColor(R.id.todo_text, Color.parseColor(C_SUB));
                    more.setInt(R.id.todo_row_root, "setBackgroundResource", R.drawable.cell_blank);
                    v.addView(R.id.todo_list, more);
                }
            }
            setOpenApp(c, v, R.id.todo_title);
            mgr.updateAppWidget(widgetId, v);
        }
    }

    private static String quadColor(String quad) {
        if ("do".equals(quad)) return "#C4695B";
        if ("plan".equals(quad)) return "#4F86B8";
        if ("delegate".equals(quad)) return "#C98B3B";
        return "#7BA428";
    }

    private static String safeIcon(String s) {
        return (s == null || s.trim().isEmpty()) ? "⭐" : s.trim();
    }

    private static void setOpenApp(Context c, RemoteViews v, int id) {
        Intent open = new Intent(c, MainActivity.class);
        v.setOnClickPendingIntent(id, PendingIntent.getActivity(
                c, 0, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
    }

    static void handleCheckin(Context c, Intent intent) {
        String id = intent.getStringExtra(EXTRA_ID);
        if (id == null) return;
        DataStore.Habit[] hs = DataStore.widgetHabits(c);
        boolean done = false;
        for (DataStore.Habit h : hs) if (h.id.equals(id)) done = h.done;
        if (done) DataStore.undo(c, id); else DataStore.checkin(c, id);
        refreshAll(c);
    }

    static void handleTodo(Context c, Intent intent) {
        String id = intent.getStringExtra(EXTRA_ID);
        if (id != null) DataStore.completeTodo(c, id);
        refreshAll(c);
    }
}
