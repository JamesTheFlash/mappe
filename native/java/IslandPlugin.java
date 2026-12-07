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
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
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
            String right = call.getString("right", "");
            String icon = call.getString("icon", "arrow");
            int rot = call.getInt("rot", 0);
            int prog = call.getInt("prog", -1);
            boolean expand = Boolean.TRUE.equals(call.getBoolean("expand", false));
            long when = 0;
            try { when = call.getData().optLong("when", 0); } catch (Throwable ignored) { }
            int col = 0xFF2F6BFF;
            try { col = Color.parseColor(call.getString("col", "#2F6BFF")); } catch (Throwable ignored) { }
            String hex = String.format("#%06X", 0xFFFFFF & col);

            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CH) == null) {
                NotificationChannel ch = new NotificationChannel(CH, "Navigazione", NotificationManager.IMPORTANCE_DEFAULT);
                ch.setSound(null, null);
                ch.enableVibration(false);
                ch.setShowBadge(false);
                nm.createNotificationChannel(ch);
            }

            Icon big = Icon.createWithBitmap(drawIcon(icon, rot, true, col));
            Icon small = Icon.createWithBitmap(drawIcon(icon, rot, false, col));

            Intent li = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
            PendingIntent pi = PendingIntent.getActivity(c, 0, li, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            Notification.Builder b = new Notification.Builder(c, CH)
                .setSmallIcon(small)
                .setLargeIcon(big)
                .setContentTitle(dist)
                .setContentText(text)
                .setSubText(sub)
                .setColor(col)
                .setContentIntent(pi)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setCategory(Notification.CATEGORY_NAVIGATION);
            if (prog >= 0) b.setProgress(100, Math.min(100, prog), false);
            if (when > System.currentTimeMillis()) {
                b.setShowWhen(true).setWhen(when).setUsesChronometer(true);
                if (Build.VERSION.SDK_INT >= 24) b.setChronometerCountDown(true);
            } else {
                b.setShowWhen(false);
            }

            String json = null;
            try {
                Bundle extras = new Bundle();
                Bundle pics = new Bundle();
                pics.putParcelable("miui.focus.pic_imageText", big);
                pics.putParcelable("miui.focus.pic_ticker", big);
                extras.putBundle("miui.focus.pics", pics);
                // Android 16 "Live Updates": HyperOS 3 puo' mostrarla in isola anche senza lista bianca
                extras.putBoolean("android.requestPromotedOngoing", true);
                String shortTxt = right.length() > 0 && right.length() <= 7 ? right : (dist.length() > 7 ? dist.substring(0, 7) : dist);
                extras.putString("android.shortCriticalText", shortTxt);
                b.addExtras(extras);

                JSONObject pic = new JSONObject().put("type", 1).put("pic", "miui.focus.pic_imageText");
                // isola grande: icona + titolo a sinistra, testo breve a destra
                JSONObject bigArea = new JSONObject()
                    .put("imageTextInfoLeft", new JSONObject()
                        .put("type", 1)
                        .put("picInfo", pic)
                        .put("textInfo", new JSONObject().put("title", clip(dist, 12))));
                if (right.length() > 0) {
                    bigArea.put("imageTextInfoRight", new JSONObject()
                        .put("type", 2)
                        .put("textInfo", new JSONObject().put("title", clip(right, 14))));
                }
                // isola piccola: icona, con anello di avanzamento se disponibile
                JSONObject small2 = new JSONObject();
                if (prog >= 0) {
                    small2.put("combinePicInfo", new JSONObject()
                        .put("picInfo", pic)
                        .put("progressInfo", new JSONObject()
                            .put("progress", Math.min(100, prog))
                            .put("colorReach", hex)
                            .put("colorUnReach", "#33FFFFFF")));
                } else {
                    small2.put("picInfo", pic);
                }
                JSONObject island = new JSONObject()
                    .put("islandProperty", 1)
                    .put("bigIslandArea", bigArea)
                    .put("smallIslandArea", small2);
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
                    .put("baseInfo", new JSONObject()
                        .put("type", 2)
                        .put("title", dist)
                        .put("content", text)
                        .put("subContent", sub)
                        .put("colorTitle", hex));
                if (prog >= 0) {
                    v2.put("progressInfo", new JSONObject()
                        .put("progress", Math.min(100, prog))
                        .put("colorProgress", hex)
                        .put("colorProgressEnd", hex));
                }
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

    private static String clip(String s, int n) {
        if (s == null) return "";
        return s.length() <= n ? s : s.substring(0, n - 1) + "\u2026";
    }

    /** Icone disegnate a mano: freccia manovra, bandierina, pedone, autobus. bg=true: tondo colorato (isola); false: bianco (barra di stato). */
    private Bitmap drawIcon(String kind, int rot, boolean bg, int col) {
        final int S = 128;
        Bitmap bm = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bm);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        if (bg) {
            p.setColor(col);
            cv.drawCircle(S / 2f, S / 2f, S / 2f, p);
        }
        p.setColor(Color.WHITE);
        p.setStyle(Paint.Style.FILL);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeCap(Paint.Cap.ROUND);
        Paint cut = new Paint(Paint.ANTI_ALIAS_FLAG);
        if (bg) cut.setColor(col); else cut.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
        cut.setStyle(Paint.Style.FILL);

        if ("flag".equals(kind)) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(9);
            cv.drawLine(40, 28, 40, 104, p);
            p.setStyle(Paint.Style.FILL);
            Path f = new Path();
            f.moveTo(44, 30); f.lineTo(94, 30); f.lineTo(82, 50); f.lineTo(94, 70); f.lineTo(44, 70); f.close();
            cv.drawPath(f, p);
        } else if ("walk".equals(kind)) {
            p.setStyle(Paint.Style.FILL);
            cv.drawCircle(68, 26, 10, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(10);
            Path w = new Path();
            w.moveTo(66, 44); w.lineTo(58, 78);               // busto
            w.moveTo(58, 78); w.lineTo(44, 106);              // gamba dietro
            w.moveTo(58, 78); w.lineTo(76, 92); w.lineTo(76, 112); // gamba avanti
            w.moveTo(63, 52); w.lineTo(86, 64);               // braccio avanti
            w.moveTo(63, 52); w.lineTo(46, 68);               // braccio dietro
            cv.drawPath(w, p);
        } else if ("bus".equals(kind) || "train".equals(kind)) {
            p.setStyle(Paint.Style.FILL);
            cv.drawRoundRect(new RectF(28, 22, 100, 96), 14, 14, p);
            cv.drawRoundRect(new RectF(37, 32, 91, 58), 6, 6, cut);   // parabrezza
            cv.drawCircle(46, 78, 5.5f, cut);                         // fari
            cv.drawCircle(82, 78, 5.5f, cut);
            cv.drawRect(37, 62, 91, 66, cut);
            cv.drawRoundRect(new RectF(36, 94, 50, 108), 4, 4, p);    // ruote
            cv.drawRoundRect(new RectF(78, 94, 92, 108), 4, 4, p);
        } else {
            cv.save();
            cv.rotate(rot, S / 2f, S / 2f);
            Path a = new Path();
            a.moveTo(64, 18); a.lineTo(100, 58); a.lineTo(77, 58); a.lineTo(77, 106);
            a.lineTo(51, 106); a.lineTo(51, 58); a.lineTo(28, 58); a.close();
            p.setStyle(Paint.Style.FILL_AND_STROKE); p.setStrokeWidth(6);
            cv.drawPath(a, p);
            cv.restore();
        }
        return bm;
    }
}
