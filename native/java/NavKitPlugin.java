package it.mappe.app;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.os.Build;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;
import android.speech.tts.TextToSpeech;

import androidx.core.content.ContextCompat;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

import java.util.Locale;

/** Voce nativa (Text-to-Speech di Android) e servizio in primo piano per la navigazione. */
@CapacitorPlugin(name = "NavKit")
public class NavKitPlugin extends Plugin {
    private TextToSpeech tts;
    private boolean ready = false;
    private String pending = null;

    @Override
    public void load() {
        tts = new TextToSpeech(getContext(), status -> {
            if (status == TextToSpeech.SUCCESS) {
                try {
                    int r = tts.setLanguage(Locale.ITALIAN);
                    if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) tts.setLanguage(Locale.getDefault());
                } catch (Throwable ignored) { }
                ready = true;
                if (pending != null) { say(pending); pending = null; }
            }
        });
    }

    private void say(String t) {
        try {
            Bundle p = new Bundle();
            p.putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC);
            tts.speak(t, TextToSpeech.QUEUE_FLUSH, p, "nav");
        } catch (Throwable ignored) { }
    }

    @PluginMethod
    public void speak(PluginCall call) {
        String t = call.getString("text");
        if (t != null && !t.isEmpty()) {
            if (!ready) pending = t; else say(t);
        }
        call.resolve();
    }

    @PluginMethod
    public void stopSpeak(PluginCall call) {
        pending = null;
        try { if (tts != null) tts.stop(); } catch (Throwable ignored) { }
        call.resolve();
    }

    @PluginMethod
    public void keepAlive(PluginCall call) {
        try {
            Context c = getContext();
            boolean ok = ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
            if (ok) {
                Intent i = new Intent(c, LocService.class);
                if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i); else c.startService(i);
            }
        } catch (Throwable ignored) { }
        call.resolve();
    }

    @PluginMethod
    public void stopKeep(PluginCall call) {
        try { getContext().stopService(new Intent(getContext(), LocService.class)); } catch (Throwable ignored) { }
        call.resolve();
    }

    // ---- GPS nativo a 1 Hz (LocationManager), indipendente dal plugin Geolocation ----
    private LocationManager lm;
    private LocationListener ll;
    private long lastGps = 0, lastAny = 0;

    private void push(Location l, boolean gps) {
        if (l == null) return;
        long now = System.currentTimeMillis();
        if (gps) {
            // offline (senza A-GPS) i primi fix sono imprecisi: li scarto solo se ne ho avuto uno buono da poco
            if (l.hasAccuracy() && l.getAccuracy() > 80 && now - lastGps < 8000) return;
            if (!l.hasAccuracy() || l.getAccuracy() <= 80) lastGps = now;
            lastAny = now;
        } else {
            if (now - lastGps < 15000) return; // con il GPS attivo ignoro la rete (salti di posizione)
            if (!l.hasAccuracy() || l.getAccuracy() > 100) return;
        }
        JSObject o = new JSObject();
        o.put("lat", l.getLatitude());
        o.put("lon", l.getLongitude());
        o.put("acc", l.hasAccuracy() ? l.getAccuracy() : 30);
        o.put("spd", l.hasSpeed() ? l.getSpeed() : -1);
        o.put("hdg", l.hasBearing() ? l.getBearing() : -1);
        o.put("gps", gps);
        notifyListeners("loc", o);
    }

    private long lastRearm = 0;
    // riregistra i provider dopo un cambio di stato (es. modalità aereo, rete assente), al massimo ogni 3 s
    private void rearm() {
        long now = System.currentTimeMillis();
        if (ll == null || now - lastRearm < 3000) return;
        lastRearm = now;
        final Context c = getContext();
        getActivity().runOnUiThread(() -> {
            try {
                if (lm == null || ll == null) return;
                lm.removeUpdates(ll);
                if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER))
                    lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, ll, Looper.getMainLooper());
                if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER))
                    lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 2000L, 0f, ll, Looper.getMainLooper());
            } catch (Throwable ignored) { }
        });
    }

    private void stopLocInner() {
        try { if (lm != null && ll != null) lm.removeUpdates(ll); } catch (Throwable ignored) { }
        ll = null;
    }

    @PluginMethod
    public void startLoc(final PluginCall call) {
        final Context c = getContext();
        boolean ok = ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        if (!ok) { JSObject r = new JSObject(); r.put("ok", false); call.resolve(r); return; }
        getActivity().runOnUiThread(() -> {
            boolean any = false;
            try {
                stopLocInner();
                lm = (LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
                ll = new LocationListener() {
                    @Override public void onLocationChanged(Location l) { push(l, LocationManager.GPS_PROVIDER.equals(l.getProvider())); }
                    @Override public void onStatusChanged(String p, int st, Bundle b) { }
                    @Override public void onProviderEnabled(String p) { rearm(); }
                    @Override public void onProviderDisabled(String p) { rearm(); }
                };
                if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, ll, Looper.getMainLooper());
                    any = true;
                    Location last = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
                    if (last != null && System.currentTimeMillis() - last.getTime() < 20000) push(last, true);
                }
                if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                    lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 2000L, 0f, ll, Looper.getMainLooper());
                    any = true;
                }
            } catch (Throwable t) { any = false; }
            JSObject r = new JSObject();
            r.put("ok", any);
            call.resolve(r);
        });
    }

    @PluginMethod
    public void stopLoc(PluginCall call) {
        stopLocInner();
        call.resolve();
    }

    @Override
    protected void handleOnDestroy() {
        stopLocInner();
        try { if (tts != null) { tts.stop(); tts.shutdown(); } } catch (Throwable ignored) { }
    }
}
