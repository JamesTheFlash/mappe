package it.mappe.app;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;

import com.getcapacitor.JSObject;
import com.getcapacitor.PermissionState;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;

import org.json.JSONObject;

import java.lang.reflect.Method;

/**
 * Navigazione sulla Isola Dinamica di Xiaomi (HyperOS: "Super Island" / notifiche in primo piano).
 * Su telefoni senza supporto diventa una normale notifica di navigazione.
 */
@CapacitorPlugin(
    name = "Island",
    permissions = { @Permission(strings = { Manifest.permission.POST_NOTIFICATIONS }, alias = "notifications") }
)
public class IslandPlugin extends Plugin {
    private static final String CH = "nav_island";
    private static final int ID = 7001;

    private JSObject status() {
        Context c = getContext();
        JSObject o = new JSObject();
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        o.put("notif", nm != null && nm.areNotificationsEnabled());
        boolean island = false;
        try {
            Class<?> k = Class.forName("android.os.SystemProperties");
            Method m = k.getDeclaredMethod("getBoolean", String.class, boolean.class);
            island = (Boolean) m.invoke(null, "persist.sys.feature.island", false);
        } catch (Throwable ignored) { }
        o.put("island", island);
        int ver = 0;
        try { ver = Settings.System.getInt(c.getContentResolver(), "notification_focus_protocol", 0); } catch (Throwable ignored) { }
        o.put("ver", ver);
        boolean focus = false;
        try {
            Bundle ex = new Bundle();
            ex.putString("package", c.getPackageName());
            Bundle r = c.getContentResolver().call(Uri.parse("content://miui.statusbar.notification.public"), "canShowFocus", null, ex);
            focus = r != null && r.getBoolean("canShowFocus", false);
        } catch (Throwable ignored) { }
        o.put("focus", focus);
        return o;
    }

    @PluginMethod
    public void ensure(PluginCall call) {
        if (Build.VERSION.SDK_INT >= 33 && getPermissionState("notifications") != PermissionState.GRANTED) {
            requestPermissionForAlias("notifications", call, "permDone");
        } else {
            call.resolve(status());
        }
    }

    @PermissionCallback
    private void permDone(PluginCall call) {
        call.resolve(status());
    }

    @PluginMethod
    public void openSettings(PluginCall call) {
        try {
            Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, getContext().getPackageName())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(i);
        } catch (Throwable ignored) { }
        call.resolve();
    }

    @PluginMethod
    public void stop(PluginCall call) {
        try {
            NotificationManager nm = (NotificationManager) getContext().getSystemService(Context.NOTIFICATION_SERVICE);
            nm.cancel(ID);
        } catch (Throwable ignored) { }
        call.resolve();
    }

    @PluginMethod
    public void update(PluginCall call) {
        try {
            Context c = getContext();
            String dist = call.getString("dist", "");
            String text = call.getString("text", "");
            String sub = call.getString("sub", "");
            int rot = call.getInt("rot", 0);
            boolean expand = Boolean.TRUE.equals(call.getBoolean("expand", false));

            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CH) == null) {
                NotificationChannel ch = new NotificationChannel(CH, "Navigazione", NotificationManager.IMPORTANCE_DEFAULT);
                ch.setSound(null, null);
                ch.enableVibration(false);
                ch.setShowBadge(false);
                nm.createNotificationChannel(ch);
            }

            Icon big = Icon.createWithBitmap(arrow(rot, true));
            Icon small = Icon.createWithBitmap(arrow(rot, false));

            Intent li = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
            PendingIntent pi = PendingIntent.getActivity(c, 0, li, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            Notification.Builder b = new Notification.Builder(c, CH)
                .setSmallIcon(small)
                .setContentTitle(dist)
                .setContentText(text)
                .setSubText(sub)
                .setContentIntent(pi)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setCategory(Notification.CATEGORY_NAVIGATION);

            String json = null;
            try {
            Bundle extras = new Bundle();
            Bundle pics = new Bundle();
            pics.putParcelable("miui.focus.pic_imageText", big);
            pics.putParcelable("miui.focus.pic_ticker", big);
            extras.putBundle("miui.focus.pics", pics);
            // Android 16 "Live Updates" (notifica promossa): HyperOS 3 su Android 16 puo' mostrarla in isola anche senza lista bianca
            extras.putBoolean("android.requestPromotedOngoing", true);
            extras.putString("android.shortCriticalText", dist.length() > 7 ? dist.substring(0, 7) : dist);
            b.addExtras(extras);

            JSONObject pic = new JSONObject().put("type", 1).put("pic", "miui.focus.pic_imageText");
            JSONObject bigArea = new JSONObject()
                .put("imageTextInfoLeft", new JSONObject()
                    .put("type", 1)
                    .put("picInfo", pic)
                    .put("textInfo", new JSONObject().put("title", dist).put("content", text).put("useHighLight", false)))
                .put("picInfo", pic);
            JSONObject island = new JSONObject()
                .put("islandProperty", 1)
                .put("bigIslandArea", bigArea)
                .put("smallIslandArea", new JSONObject().put("picInfo", pic));
            JSONObject v2 = new JSONObject()
                .put("protocol", 1)
                .put("islandProperty", 1)
                .put("business", "navigation")
                .put("enableFloat", expand)
                .put("updatable", true)
                .put("ticker", dist + " " + text)
                .put("tickerPic", "miui.focus.pic_ticker")
                .put("aodTitle", dist + " · " + text)
                .put("param_island", island)
                .put("baseInfo", new JSONObject().put("title", dist).put("content", text).put("colorTitle", "#2F6BFF").put("type", 2));
            json = new JSONObject().put("param_v2", v2).toString();
            } catch (Throwable x) { /* parte Xiaomi opzionale: la notifica normale parte comunque */ }

            Notification n = b.build();
            if (json != null) n.extras.putString("miui.focus.param", json);
            nm.notify(ID, n);
            call.resolve();
        } catch (Throwable e) {
            call.reject(String.valueOf(e.getMessage()));
        }
    }

    private Bitmap arrow(int rot, boolean bg) {
        int S = 128;
        Bitmap bm = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bm);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        if (bg) {
            p.setColor(0xFF2F6BFF);
            cv.drawCircle(S / 2f, S / 2f, S / 2f, p);
        }
        p.setColor(Color.WHITE);
        cv.save();
        cv.rotate(rot, S / 2f, S / 2f);
        Path a = new Path();
        a.moveTo(64, 22); a.lineTo(98, 92); a.lineTo(64, 76); a.lineTo(30, 92); a.close();
        cv.drawPath(a, p);
        cv.restore();
        return bm;
    }
}
