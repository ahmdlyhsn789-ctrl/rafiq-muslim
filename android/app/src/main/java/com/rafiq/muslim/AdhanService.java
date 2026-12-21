package com.rafiq.muslim;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.IBinder;

import androidx.core.app.NotificationCompat;

public class AdhanService extends Service {

    private MediaPlayer player;
    private static final String CHANNEL_ID = "adhan_playback";
    private static final int NOTIFICATION_ID = 30001;

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String name = intent != null
                ? intent.getStringExtra("name")
                : "الصلاة";

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("حان موعد صلاة " + name)
                .setContentText("رفيق المسلم - جاري تشغيل الأذان")
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }

        stopPlayer();

        try {
            player = new MediaPlayer();

            player.setAudioAttributes(
                    new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
            );

            AssetFileDescriptor afd = getResources().openRawResourceFd(R.raw.adhan);

            try {
                player.setDataSource(
                        afd.getFileDescriptor(),
                        afd.getStartOffset(),
                        afd.getLength()
                );
            } finally {
                afd.close();
            }

            player.setOnPreparedListener(mp -> mp.start());

            player.setOnCompletionListener(mp -> {
                stopPlayer();
                stopForeground(true);
                stopSelf();
            });

            player.setOnErrorListener((mp, what, extra) -> {
                stopPlayer();
                stopForeground(true);
                stopSelf();
                return true;
            });

            player.prepareAsync();

        } catch (Exception e) {
            android.util.Log.e("AdhanService", "خطأ تشغيل الأذان", e);
            stopPlayer();
            stopForeground(true);
            stopSelf();
        }

        return START_NOT_STICKY;
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "تشغيل الأذان",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("إشعار أثناء تشغيل صوت الأذان");

            NotificationManager manager =
                    getSystemService(NotificationManager.class);
            manager.createNotificationChannel(channel);
        }
    }

    private void stopPlayer() {
        if (player != null) {
            try {
                if (player.isPlaying()) player.stop();
            } catch (Exception ignored) {}

            player.release();
            player = null;
        }
    }

    @Override
    public void onDestroy() {
        stopPlayer();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
