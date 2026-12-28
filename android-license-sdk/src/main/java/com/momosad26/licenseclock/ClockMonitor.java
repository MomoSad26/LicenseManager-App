package com.momosad26.licenseclock;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** Activity-scoped observer. Pair start/stop with onResume/onPause. */
public final class ClockMonitor {
    private final Activity activity;
    private final Runnable validate;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean running;
    private final Runnable tick = this::refresh;
    private final ContentObserver observer = new ContentObserver(handler) {
        @Override public void onChange(boolean selfChange) { refresh(); }
    };
    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) { refresh(); }
    };

    public ClockMonitor(Activity activity, Runnable validate) {
        this.activity = activity;
        this.validate = validate;
    }

    public void start() {
        if (running) return;
        running = true;
        activity.getContentResolver().registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.AUTO_TIME), false, observer);
        IntentFilter filter = new IntentFilter(Intent.ACTION_TIME_CHANGED);
        if (Build.VERSION.SDK_INT >= 33)
            activity.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED);
        else activity.registerReceiver(receiver, filter);
        refresh();
    }

    public void stop() {
        if (!running) return;
        running = false;
        handler.removeCallbacks(tick);
        activity.unregisterReceiver(receiver);
        activity.getContentResolver().unregisterContentObserver(observer);
    }

    public void refresh() {
        if (!running || activity.isFinishing() || activity.isDestroyed()) return;
        handler.removeCallbacks(tick);
        validate.run();
        if (running && !activity.isFinishing()) handler.postDelayed(tick, 60_000L);
    }

    public static void openSettings(Activity activity) {
        try {
            activity.startActivity(new Intent(Settings.ACTION_DATE_SETTINGS));
        } catch (RuntimeException unavailable) {
            Toast.makeText(activity, "Abre Ajustes y busca Fecha y hora.", Toast.LENGTH_LONG).show();
        }
    }

    public void showLock(String error) {
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        LinearLayout page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER_VERTICAL);
        int pad = (int) (24 * activity.getResources().getDisplayMetrics().density);
        page.setPadding(pad, 2 * pad, pad, 2 * pad);
        scroll.addView(page);
        TextView title = new TextView(activity);
        title.setText("Acceso temporalmente bloqueado");
        title.setTextSize(23);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        page.addView(title);
        TextView body = new TextView(activity);
        body.setTextSize(17);
        body.setPadding(0, pad, 0, pad);
        body.setText(error + "\n\nAl corregirse la hora, recuperarás el acceso si tu licencia sigue vigente. El vencimiento original se mantiene.");
        page.addView(body);
        Button settings = new Button(activity);
        settings.setText("Abrir ajustes de fecha y hora");
        settings.setOnClickListener(v -> openSettings(activity));
        page.addView(settings);
        Button retry = new Button(activity);
        retry.setText("Volver a comprobar");
        retry.setOnClickListener(v -> refresh());
        page.addView(retry);
        activity.setContentView(scroll);
    }
}
