package it.mappe.app;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.hardware.GeomagneticField;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.AudioManager;
import android.view.Surface;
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
        lastLat = l.getLatitude(); lastLon = l.getLongitude(); lastAlt = l.hasAltitude() ? l.getAltitude() : 0; haveLoc = true;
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

    // ---- Bussola nativa: vettore di rotazione Android -> direzione verso cui punta il telefono (nord geografico) ----
    // Indipendente dagli eventi deviceorientation della WebView (spesso assenti o limitati): arriva al JS come evento "hdg".
    private SensorManager sm;
    private SensorEventListener sl;
    private boolean oriWanted = false;
    private final float[] rotM = new float[9];
    private final float[] gravV = new float[3], magV = new float[3];
    private boolean haveG = false, haveM = false, useRotVec = false;
    private long lastHdgEmit = 0;
    private float lastHdgSent = -999f;
    private int sensorAcc = -1;
    private double lastLat = 0, lastLon = 0, lastAlt = 0;
    private boolean haveLoc = false;
    private float decl = 0f;
    private long declAt = 0;

    private void refreshDecl() {
        long now = System.currentTimeMillis();
        if (now - declAt < 60000) return;
        declAt = now;
        try {
            if (!haveLoc) {
                LocationManager m = (LocationManager) getContext().getSystemService(Context.LOCATION_SERVICE);
                Location l = null;
                try { l = m.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER); } catch (Throwable ignored) { }
                if (l == null) try { l = m.getLastKnownLocation(LocationManager.GPS_PROVIDER); } catch (Throwable ignored) { }
                if (l == null) try { l = m.getLastKnownLocation(LocationManager.NETWORK_PROVIDER); } catch (Throwable ignored) { }
                if (l != null) { lastLat = l.getLatitude(); lastLon = l.getLongitude(); lastAlt = l.hasAltitude() ? l.getAltitude() : 0; haveLoc = true; }
            }
            if (haveLoc) decl = new GeomagneticField((float) lastLat, (float) lastLon, (float) lastAlt, now).getDeclination();
        } catch (Throwable ignored) { }
    }

    @SuppressWarnings("deprecation")
    private int displayRotation() {
        try { return getActivity().getWindowManager().getDefaultDisplay().getRotation(); } catch (Throwable t) { return Surface.ROTATION_0; }
    }

    // Somma di due vettori orizzontali: dove punta il retro del telefono (in piedi, su un supporto) e dove punta
    // il bordo "alto" dello schermo (telefono piatto o inclinato in mano). Ognuno pesa quanto e' orizzontale,
    // quindi la direzione resta corretta a qualsiasi inclinazione e in qualsiasi rotazione dello schermo.
    private void emitHeading() {
        long now = System.currentTimeMillis();
        if (now - lastHdgEmit < 33) return;
        float[] R = rotM;
        float ux, uy;
        switch (displayRotation()) {
            case Surface.ROTATION_90:  ux =  R[0]; uy =  R[3]; break;
            case Surface.ROTATION_180: ux = -R[1]; uy = -R[4]; break;
            case Surface.ROTATION_270: ux = -R[0]; uy = -R[3]; break;
            default:                   ux =  R[1]; uy =  R[4]; break;
        }
        float ex = -R[2] + ux, ny = -R[5] + uy;
        if (Math.hypot(ex, ny) < 0.15) return;
        refreshDecl();
        float h = (float) Math.toDegrees(Math.atan2(ex, ny)) + decl;
        h = ((h % 360f) + 360f) % 360f;
        float d = Math.abs(((h - lastHdgSent + 540f) % 360f) - 180f);
        if (lastHdgSent > -900f && d < 0.4f && now - lastHdgEmit < 400) return;
        lastHdgEmit = now;
        lastHdgSent = h;
        JSObject o = new JSObject();
        o.put("h", h);
        o.put("acc", sensorAcc);
        notifyListeners("hdg", o);
    }

    private void regOri() {
        unregOri();
        try {
            sm = (SensorManager) getContext().getSystemService(Context.SENSOR_SERVICE);
            if (sm == null) return;
            Sensor rv = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
            sl = new SensorEventListener() {
                @Override public void onAccuracyChanged(Sensor s, int a) { sensorAcc = a; }
                @Override public void onSensorChanged(SensorEvent e) {
                    try {
                        int t = e.sensor.getType();
                        if (t == Sensor.TYPE_ROTATION_VECTOR) {
                            SensorManager.getRotationMatrixFromVector(rotM, e.values);
                            emitHeading();
                        } else if (t == Sensor.TYPE_ACCELEROMETER) {
                            for (int i = 0; i < 3; i++) gravV[i] = haveG ? gravV[i] + 0.15f * (e.values[i] - gravV[i]) : e.values[i];
                            haveG = true;
                            if (haveM && SensorManager.getRotationMatrix(rotM, null, gravV, magV)) emitHeading();
                        } else if (t == Sensor.TYPE_MAGNETIC_FIELD) {
                            for (int i = 0; i < 3; i++) magV[i] = haveM ? magV[i] + 0.15f * (e.values[i] - magV[i]) : e.values[i];
                            haveM = true;
                        }
                    } catch (Throwable ignored) { }
                }
            };
            if (rv != null) {
                useRotVec = true;
                sm.registerListener(sl, rv, SensorManager.SENSOR_DELAY_GAME);
            } else {
                useRotVec = false;
                Sensor ac = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER), mg = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
                if (ac == null || mg == null) { sl = null; return; }
                haveG = false; haveM = false;
                sm.registerListener(sl, ac, SensorManager.SENSOR_DELAY_GAME);
                sm.registerListener(sl, mg, SensorManager.SENSOR_DELAY_GAME);
            }
        } catch (Throwable t) { sl = null; }
    }

    private void unregOri() {
        try { if (sm != null && sl != null) sm.unregisterListener(sl); } catch (Throwable ignored) { }
        sl = null;
        lastHdgSent = -999f;
    }

    @PluginMethod
    public void startOri(final PluginCall call) {
        oriWanted = true;
        getActivity().runOnUiThread(() -> {
            regOri();
            JSObject r = new JSObject();
            r.put("ok", sl != null);
            r.put("type", useRotVec ? "rotation_vector" : "accel_magnetic");
            call.resolve(r);
        });
    }

    @PluginMethod
    public void stopOri(PluginCall call) {
        oriWanted = false;
        unregOri();
        call.resolve();
    }

    // il sensore si spegne quando l'app va in secondo piano (batteria) e riparte da solo al ritorno
    @Override
    protected void handleOnPause() { unregOri(); }

    @Override
    protected void handleOnResume() { if (oriWanted) regOri(); }

    @Override
    protected void handleOnDestroy() {
        stopLocInner();
        unregOri();
        try { if (tts != null) { tts.stop(); tts.shutdown(); } } catch (Throwable ignored) { }
    }
}
