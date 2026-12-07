package it.mappe.app;

import android.content.Intent;
import android.os.Bundle;
import com.getcapacitor.BridgeActivity;
import org.json.JSONObject;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(IslandPlugin.class);
        registerPlugin(NavKitPlugin.class);
        registerPlugin(UpdaterPlugin.class);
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
        if (i == null) return;
        String tx = null;
        if (Intent.ACTION_SEND.equals(i.getAction())) tx = i.getStringExtra(Intent.EXTRA_TEXT);
        else if (Intent.ACTION_PROCESS_TEXT.equals(i.getAction())) {
            CharSequence c = i.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT);
            if (c != null) tx = c.toString();
        }
        if (tx == null) return;
        final String t = tx;
        final String js = "window.__sharedText=" + JSONObject.quote(t) + ";if(window.__shared)window.__shared(window.__sharedText);";
        getWindow().getDecorView().postDelayed(() -> {
            try { getBridge().getWebView().evaluateJavascript(js, null); } catch (Throwable ignored) { }
        }, 1200);
    }
}
