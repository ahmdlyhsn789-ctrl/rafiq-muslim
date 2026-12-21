package com.rafiq.muslim;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;

import org.json.JSONArray;
import org.json.JSONObject;

@CapacitorPlugin(name = "AdhanScheduler")
public class AdhanSchedulerPlugin extends Plugin {

    @PluginMethod
    public void scheduleAdhans(PluginCall call) {
        try {
            Context context = getContext();
            AlarmManager manager =
                (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                !manager.canScheduleExactAlarms()) {
                call.reject("يجب السماح للتطبيق بالتنبيهات والمنبهات من إعدادات أندرويد");
                return;
            }

            JSArray alarms = call.getArray("alarms");
            if (alarms == null) {
                call.reject("لم يتم إرسال مواعيد الصلاة");
                return;
            }

            // Cancel previously scheduled adhan alarms
            for (int id = 20000; id < 20035; id++) {
                Intent oldIntent = new Intent(context, AdhanReceiver.class);
                PendingIntent oldPending = PendingIntent.getBroadcast(
                    context, id, oldIntent,
                    PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE
                );
                if (oldPending != null) {
                    manager.cancel(oldPending);
                    oldPending.cancel();
                }
            }

            JSONArray saved = new JSONArray();
            long now = System.currentTimeMillis();

            for (int i = 0; i < alarms.length(); i++) {
                JSONObject item = alarms.getJSONObject(i);
                long at = item.getLong("at");
                String name = item.getString("name");

                if (at <= now) continue;

                int id = 20000 + i;

                Intent intent = new Intent(context, AdhanReceiver.class);
                intent.putExtra("name", name);
                intent.putExtra("id", id);

                PendingIntent pending = PendingIntent.getBroadcast(
                    context,
                    id,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                );

                manager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    at,
                    pending
                );

                JSONObject entry = new JSONObject();
                entry.put("at", at);
                entry.put("name", name);
                entry.put("id", id);
                saved.put(entry);
            }

            context.getSharedPreferences("adhan_schedule", Context.MODE_PRIVATE)
                .edit()
                .putString("alarms", saved.toString())
                .apply();

            JSObject result = new JSObject();
            result.put("count", saved.length());
            call.resolve(result);

        } catch (Exception e) {
            call.reject("تعذر جدولة الأذان: " + e.getMessage());
        }
    }
}
