package com.cybertv.app;

import android.Manifest;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.webkit.JavascriptInterface;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // طلب إذن الإشعارات في أندرويد 13 فما فوق
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }

        // ربط جسر الإشعارات الفورية مع الواجهة
        if (getBridge() != null && getBridge().getWebView() != null) {
            getBridge().getWebView().addJavascriptInterface(new Object() {
                @JavascriptInterface
                public void notifyPhone(String id, String title, String body) {
                    SharedPreferences prefs = getSharedPreferences("cybertv_prefs", Context.MODE_PRIVATE);
                    String lastId = prefs.getString("last_notified_id", "");
                    if (!id.equals(lastId)) {
                        prefs.edit().putString("last_notified_id", id).apply();
                        NewsCheckReceiver.showSystemNotification(MainActivity.this, title, body, id.hashCode());
                    }
                }
            }, "CyberNative");
        }

        scheduleBackgroundNewsCheck();
    }

    private void scheduleBackgroundNewsCheck() {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, NewsCheckReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this, 2026, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        if (alarmManager != null) {
            alarmManager.setInexactRepeating(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    SystemClock.elapsedRealtime() + 60 * 1000,
                    AlarmManager.INTERVAL_FIFTEEN_MINUTES,
                    pendingIntent
            );
        }
    }
}
