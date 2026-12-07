package it.mappe.app;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;

import androidx.core.content.ContextCompat;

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

    @Override
    protected void handleOnDestroy() {
        try { if (tts != null) { tts.stop(); tts.shutdown(); } } catch (Throwable ignored) { }
    }
}
