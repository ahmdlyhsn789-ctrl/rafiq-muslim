package com.rafiq.muslim;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

public class AdhanBootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;

        String action = intent.getAction();
        if (action == null) return;

        if (!action.equals(Intent.ACTION_BOOT_COMPLETED)
                && !action.equals(Intent.ACTION_MY_PACKAGE_REPLACED)
                && !action.equals(Intent.ACTION_TIME_CHANGED)
                && !action.equals(Intent.ACTION_TIMEZONE_CHANGED)) {
            return;
        }

        try {
            String data = context.getSharedPreferences(
                    "adhan_schedule", Context.MODE_PRIVATE
            ).getString("alarms", "[]");

            JSONArray alarms = new JSONArray(data);
            AlarmManager manager = (AlarmManager)
                    context.getSystemService(Context.ALARM_SERVICE);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    && !manager.canScheduleExactAlarms()) {
                return;
            }

            long now = System.currentTimeMillis();

            for (int i = 0; i < alarms.length(); i++) {
                JSONObject item = alarms.getJSONObject(i);
                long at = item.getLong("at");

                if (at <= now) continue;

                int id = item.getInt("id");
                String name = item.getString("name");

                Intent alarmIntent = new Intent(context, AdhanReceiver.class);
                alarmIntent.putExtra("name", name);
                alarmIntent.putExtra("id", id);

                PendingIntent pending = PendingIntent.getBroadcast(
                        context, id, alarmIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT
                                | PendingIntent.FLAG_IMMUTABLE
                );

                manager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP, at, pending
                );
            }
        } catch (Exception e) {
            android.util.Log.e("AdhanBootReceiver",
                    "تعذر استرجاع مواعيد الأذان", e);
        }
    }
}
