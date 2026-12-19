package de.foxbrowser.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/** Such-Widget fuer den Startbildschirm: Suchleiste, Mikrofon, QR-Scanner. */
public class FoxWidget extends AppWidgetProvider {
    @Override
    public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) {
        int layout = ctx.getResources().getIdentifier("fox_widget", "layout", ctx.getPackageName());
        int bar = ctx.getResources().getIdentifier("fox_w_bar", "id", ctx.getPackageName());
        int mic = ctx.getResources().getIdentifier("fox_w_mic", "id", ctx.getPackageName());
        int qr = ctx.getResources().getIdentifier("fox_w_qr", "id", ctx.getPackageName());
        if (layout == 0) return;
        for (int id : ids) {
            RemoteViews v = new RemoteViews(ctx.getPackageName(), layout);
            v.setOnClickPendingIntent(bar, pi(ctx, "searchbar", 1));
            v.setOnClickPendingIntent(mic, pi(ctx, "voice", 2));
            v.setOnClickPendingIntent(qr, pi(ctx, "qr", 3));
            mgr.updateAppWidget(id, v);
        }
    }

    private static PendingIntent pi(Context ctx, String mode, int code) {
        Intent i = new Intent(ctx, MainActivity.class);
        i.setAction("de.foxbrowser.SHORTCUT");
        i.putExtra("fox_shortcut", mode);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(ctx, 700 + code, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
