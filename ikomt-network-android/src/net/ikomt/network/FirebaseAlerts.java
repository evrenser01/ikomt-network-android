package net.ikomt.network;

import android.content.SharedPreferences;
import java.util.HashMap;
import java.util.Map;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

public final class FirebaseAlerts extends FirebaseMessagingService {
    @Override
    public void onMessageReceived(RemoteMessage message) {
        Map<String, String> data = message.getData();
        String type = data.get("type");
        String event = data.get("event");
        if ("daily_quote".equals(type) || "network_message".equals(type)) {
            QuoteInbox.receive(this, event, data);
            return;
        }
        if (!QuoteInbox.syncAccount(this)) return;

        RemoteMessage.Notification notification = message.getNotification();
        if (notification != null) {
            AttendanceAlerts.post(this, 2,
                notification.getTitle() == null ? "IKOMT Network" : notification.getTitle(),
                notification.getBody() == null ? "Yeni bildiriminiz var" : notification.getBody(), 0);
            return;
        }
        String thread = data.get("thread");
        if (event == null || !event.matches("[A-Za-z0-9_-]{1,100}")
                || thread == null || !thread.matches("[0-9]{1,9}")) return;
        SharedPreferences seen = getSharedPreferences("ikomt_push_events", MODE_PRIVATE);
        if (System.currentTimeMillis() - seen.getLong(event, 0) < 86400000L) return;

        String title;
        String body;
        if ("attendance".equals(type)) {
            title = "IKOMT Yoklama";
            body = "Yeni bir yoklama fişi açıldı.";
        } else if ("question".equals(type) || "reply".equals(type)) {
            title = "IKOMT Ders Soruları";
            body = "reply".equals(type) ? "Ders sorunuza yanıt geldi." : "Yeni bir ders mesajınız var.";
        } else {
            return;
        }
        if (event.startsWith("question-") && QuoteInbox.validId(event)) {
            Map<String, String> entry = new HashMap<>(data);
            entry.put("title", title);
            entry.put("body", body);
            QuoteInbox.receive(this, event, entry);
            return;
        }
        if (AttendanceAlerts.post(this, event.hashCode(), title, body, 0, Integer.parseInt(thread))) {
            long now = System.currentTimeMillis();
            SharedPreferences.Editor edit = seen.edit();
            for (String key : seen.getAll().keySet()) {
                if (now - seen.getLong(key, 0) >= 86400000L) edit.remove(key);
            }
            edit.putLong(event, now).apply();
        }
    }
}
