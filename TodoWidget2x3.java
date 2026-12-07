package com.zhangdawang.everyday;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;

/** 待办小组件 2×3：显示 6 条未完成待办。 */
public class TodoWidget2x3 extends AppWidgetProvider {
    @Override
    public void onUpdate(Context c, AppWidgetManager mgr, int[] ids) {
        WidgetHelper.updateTodo(c, mgr, ids, 6, TodoWidget2x3.class);
    }

    @Override
    public void onReceive(Context c, Intent intent) {
        super.onReceive(c, intent);
        if (WidgetHelper.ACTION_TODO.equals(intent.getAction())) WidgetHelper.handleTodo(c, intent);
    }
}
