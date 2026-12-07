package com.zhangdawang.everyday;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;

/** 打卡小组件 2×2：最多 4 个习惯。 */
public class CheckinWidget2x2 extends AppWidgetProvider {
    @Override
    public void onUpdate(Context c, AppWidgetManager mgr, int[] ids) {
        WidgetHelper.updateCheckin(c, mgr, ids, 4, CheckinWidget2x2.class);
    }

    @Override
    public void onReceive(Context c, Intent intent) {
        super.onReceive(c, intent);
        if (WidgetHelper.ACTION_CHECKIN.equals(intent.getAction())) WidgetHelper.handleCheckin(c, intent);
    }
}
