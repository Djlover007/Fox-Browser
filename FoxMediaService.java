package de.foxbrowser.app;

import android.app.Notification;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

// Haelt die App am Leben, solange im Hintergrund Musik oder ein Video laeuft,
// und zeigt die Wiedergabe-Steuerung in der Benachrichtigung und auf dem Sperrbildschirm.
public class FoxMediaService extends Service {
    static final String CH = "fox_media";
    static final int NID = 4711;

    @Override
    public IBinder onBind(Intent i) {
        return null;
    }

    @Override
    public int onStartCommand(Intent i, int flags, int startId) {
        String a = i == null ? null : i.getAction();
        if ("stop".equals(a)) {
            KiwiPlugin.mediaCommand("stop");
            stopSelf();
            return START_NOT_STICKY;
        }
        if (a != null) KiwiPlugin.mediaCommand(a);
        Notification n = KiwiPlugin.mediaNotification(this);
        if (n == null) {
            stopSelf();
            return START_NOT_STICKY;
        }
        try {
            if (Build.VERSION.SDK_INT >= 29) startForeground(NID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
            else startForeground(NID, n);
            KiwiPlugin.mediaServiceOn(true);
        } catch (Throwable e) {
            KiwiPlugin.logTo(getApplicationContext(), "Hintergrund-Wiedergabe ging nicht: " + e);
            stopSelf();
        }
        return START_NOT_STICKY;
    }

    @Override
    public void onTaskRemoved(Intent root) {
        // App aus der Übersicht gewischt: Wiedergabe beenden
        KiwiPlugin.mediaCommand("stop");
        stopSelf();
        super.onTaskRemoved(root);
    }

    @Override
    public void onDestroy() {
        KiwiPlugin.mediaServiceOn(false);
        try {
            if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE);
            else stopForeground(true);
        } catch (Throwable e) {
            // egal
        }
        super.onDestroy();
    }
}
