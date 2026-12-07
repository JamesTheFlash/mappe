package it.mappe.app;

import android.content.Intent;
import android.os.Bundle;
import com.getcapacitor.BridgeActivity;
import org.json.JSONObject;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(IslandPlugin.class);
        super.onCreate(savedInstanceState);
        handleShare(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleShare(intent);
    }

    /** "Condividi → Mappe": il testo condiviso (di solito un link Google Maps) viene passato alla pagina. */
    private void handleShare(Intent i) {
        if (i == null || !Intent.ACTION_SEND.equals(i.getAction())) return;
        final String t = i.getStringExtra(Intent.EXTRA_TEXT);
        if (t == null) return;
        final String js = "window.__sharedText=" + JSONObject.quote(t) + ";if(window.__shared)window.__shared(window.__sharedText);";
        getWindow().getDecorView().postDelayed(() -> {
            try { getBridge().getWebView().evaluateJavascript(js, null); } catch (Throwable ignored) { }
        }, 1200);
    }
}
