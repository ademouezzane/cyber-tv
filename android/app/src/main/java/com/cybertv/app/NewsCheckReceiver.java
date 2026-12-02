package com.cybertv.app;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class NewsCheckReceiver extends BroadcastReceiver {
    public static final String CHANNEL_ID = "cybertv_news_channel";
    private static final String NEWS_URL = "https://raw.githubusercontent.com/ademouezzane/cyber-tv/main/news.json";

    @Override
    public void onReceive(Context context, Intent intent) {
        new Thread(() -> {
            try {
                URL url = new URL(NEWS_URL + "?t=" + System.currentTimeMillis());
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                conn.setRequestMethod("GET");

                if (conn.getResponseCode() == 200) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) sb.append(line);
                    reader.close();

                    JSONArray arr = new JSONArray(sb.toString());
                    if (arr.length() > 0) {
                        JSONObject latest = arr.getJSONObject(0);
                        String id = latest.optString("id", "");
                        String title = latest.optString("title", "Cyber TV");
                        String body = latest.optString("body", "");

                        SharedPreferences prefs = context.getSharedPreferences("cybertv_prefs", Context.MODE_PRIVATE);
                        String lastSeenId = prefs.getString("last_notified_id", "");

                        if (!id.isEmpty() && !id.equals(lastSeenId)) {
                            prefs.edit().putString("last_notified_id", id).apply();
                            showSystemNotification(context, title, body, id.hashCode());
                        }
                    }
                }
            } catch (Exception ignored) {}
        }).start();
    }

    public static void showSystemNotification(Context context, String title, String body, int notifId) {
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "أخبار وتنبيهات Cyber TV",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("إشعارات المباريات والتحديثات المباشرة");
            manager.createNotificationChannel(channel);
        }

        Intent openIntent = new Intent(context, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, notifId, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        manager.notify(notifId, builder.build());
    }
}
