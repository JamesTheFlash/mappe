package it.mappe.app;

import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;

import androidx.core.content.FileProvider;

import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

import java.io.File;

/** Scarica l'APK dell'ultima build e apre l'installazione di Android (si installa sopra la versione attuale). */
@CapacitorPlugin(name = "Updater")
public class UpdaterPlugin extends Plugin {
    private long dlId = -1;
    private BroadcastReceiver rx;

    @PluginMethod
    public void install(PluginCall call) {
        final String url = call.getString("url");
        if (url == null || url.isEmpty()) { call.reject("url"); return; }
        final Context c = getContext();
        if (Build.VERSION.SDK_INT >= 26 && !c.getPackageManager().canRequestPackageInstalls()) {
            try {
                Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + c.getPackageName()));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                c.startActivity(i);
            } catch (Throwable ignored) { }
            call.reject("perm");
            return;
        }
        try {
            File dir = c.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
            final File f = new File(dir, "Mappe-update.apk");
            if (f.exists()) f.delete();
            DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url));
            r.setTitle("Mappe - aggiornamento");
            r.setMimeType("application/vnd.android.package-archive");
            r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            r.setDestinationUri(Uri.fromFile(f));
            final DownloadManager dm = (DownloadManager) c.getSystemService(Context.DOWNLOAD_SERVICE);
            dlId = dm.enqueue(r);
            if (rx != null) { try { c.unregisterReceiver(rx); } catch (Throwable ignored) { } }
            rx = new BroadcastReceiver() {
                @Override
                public void onReceive(Context ctx, Intent in) {
                    long got = in.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1);
                    if (got != dlId) return;
                    boolean ok = false;
                    Cursor cu = null;
                    try {
                        cu = dm.query(new DownloadManager.Query().setFilterById(got));
                        if (cu != null && cu.moveToFirst()) {
                            int st = cu.getInt(cu.getColumnIndex(DownloadManager.COLUMN_STATUS));
                            ok = st == DownloadManager.STATUS_SUCCESSFUL;
                        }
                    } catch (Throwable ignored) { }
                    finally { if (cu != null) cu.close(); }
                    try { ctx.unregisterReceiver(this); } catch (Throwable ignored) { }
                    rx = null;
                    if (!ok || !f.exists()) return;
                    try {
                        Uri u = FileProvider.getUriForFile(ctx, ctx.getPackageName() + ".fileprovider", f);
                        Intent i = new Intent(Intent.ACTION_VIEW);
                        i.setDataAndType(u, "application/vnd.android.package-archive");
                        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                        ctx.startActivity(i);
                    } catch (Throwable ignored) { }
                }
            };
            IntentFilter flt = new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
            if (Build.VERSION.SDK_INT >= 33) c.registerReceiver(rx, flt, Context.RECEIVER_EXPORTED);
            else c.registerReceiver(rx, flt);
            call.resolve();
        } catch (Throwable e) {
            call.reject(String.valueOf(e.getMessage()));
        }
    }
}
