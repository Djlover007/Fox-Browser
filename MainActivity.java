package de.foxbrowser.app;

import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;

import java.io.PrintWriter;
import java.io.StringWriter;

import androidx.activity.OnBackPressedCallback;

import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    private static boolean crashHook = false;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        // Abstuerze ins Fehlerprotokoll schreiben (Einstellungen > Fehlerprotokoll)
        if (!crashHook) {
            crashHook = true;
            final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
            final android.content.Context app = getApplicationContext();
            Thread.setDefaultUncaughtExceptionHandler((th, ex) -> {
                try {
                    StringWriter sw = new StringWriter();
                    ex.printStackTrace(new PrintWriter(sw));
                    String st = sw.toString();
                    KiwiPlugin.logTo(app, "ABSTURZ (" + th.getName() + "): " + (st.length() > 4000 ? st.substring(0, 4000) : st));
                } catch (Throwable e) {
                    // egal
                }
                if (prev != null) prev.uncaughtException(th, ex);
            });
        }
        registerPlugin(KiwiPlugin.class);
        registerPlugin(UpdatePlugin.class);
        super.onCreate(savedInstanceState);
        // Zuletzt eingetragen = zuerst gefragt: Zurueck geht erst an die Oberflaeche (Tab, Blatt, Suche ...)
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                KiwiPlugin.onBack(MainActivity.this);
            }
        });
        KiwiPlugin.deliver(getIntent());
    }

    @Override
    protected void onUserLeaveHint() {
        super.onUserLeaveHint();
        KiwiPlugin.onLeave(this);
    }

    @Override
    public void onPictureInPictureModeChanged(boolean isInPictureInPictureMode, Configuration newConfig) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig);
        KiwiPlugin.onPip(isInPictureInPictureMode);
    }

    @Override
    public void onStop() {
        super.onStop();
        KiwiPlugin.onStopped();
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        KiwiPlugin.onTrim(level);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        KiwiPlugin.deliver(intent);
    }
}
