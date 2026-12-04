package de.foxbrowser.app;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.OnBackPressedCallback;

import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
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
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        KiwiPlugin.deliver(intent);
    }
}
