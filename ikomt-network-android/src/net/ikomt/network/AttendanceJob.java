package net.ikomt.network;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.webkit.CookieManager;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.FutureTask;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.net.ssl.HttpsURLConnection;

public final class AttendanceJob extends JobService {
    private static final int JOB_ID = 4201;
    private static final long PERIOD = 15 * 60 * 1000L;
    private static final String PROFILE = "https://ikomt.net/profilim/?ikomt_panel=ders";
    private static final Pattern TITLE = Pattern.compile(
        "<h3\\b[^>]*\\bid=[\"']ikomt-yoklamalarim-title[\"'][^>]*>(.*?)</h3>",
        Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern PENDING = Pattern.compile("(\\d{1,8})\\s+gün beyan bekliyor");
    static boolean appVisible;
    private FutureTask<Void> work;
    private int runId;

    static void schedule(Context context) {
        JobScheduler scheduler = context.getSystemService(JobScheduler.class);
        for (JobInfo job : scheduler.getAllPendingJobs()) {
            if (job.getId() == JOB_ID) return;
        }
        scheduler.schedule(new JobInfo.Builder(JOB_ID, new ComponentName(context, AttendanceJob.class))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(PERIOD)
            .build());
    }

    static void cancel(Context context) {
        context.getSystemService(JobScheduler.class).cancel(JOB_ID);
    }

    @Override
    public boolean onStartJob(JobParameters params) {
        if (appVisible) return false;
        String cookie = CookieManager.getInstance().getCookie(PROFILE);
        if (cookie == null || !cookie.contains("wordpress_logged_in_")) return false;

        int currentRun = ++runId;
        Handler main = new Handler(Looper.getMainLooper());
        work = new FutureTask<>(() -> {
            Integer count = fetchCount(cookie);
            main.post(() -> {
                if (currentRun != runId) return;
                work = null;
                if (!appVisible && count != null
                        && cookie.equals(CookieManager.getInstance().getCookie(PROFILE))) {
                    AttendanceAlerts.update(this, count);
                }
                jobFinished(params, false);
            });
            return null;
        });
        new Thread(work, "ikomt-attendance").start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        runId++;
        if (work != null) {
            work.cancel(true);
            work = null;
        }
        return false;
    }

    private static Integer fetchCount(String cookie) {
        HttpsURLConnection connection = null;
        try {
            connection = (HttpsURLConnection) new URL(PROFILE).openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setUseCaches(false);
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);
            connection.setRequestProperty("Cookie", cookie);
            if (connection.getResponseCode() != 200) return null;
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    connection.getInputStream(), StandardCharsets.UTF_8))) {
                StringBuilder markup = new StringBuilder();
                char[] buffer = new char[8192];
                int size;
                while (markup.length() < 2_000_000 && (size = reader.read(buffer)) != -1) {
                    markup.append(buffer, 0, size);
                    Integer count = parseCount(markup);
                    if (count != null) return count;
                }
            }
        } catch (IOException ignored) {
            // The next scheduled check can retry with a valid connection.
        } finally {
            if (connection != null) connection.disconnect();
        }
        return null;
    }

    static Integer parseCount(CharSequence markup) {
        Matcher title = TITLE.matcher(markup);
        if (!title.find()) return null;
        Matcher pending = PENDING.matcher(title.group(1));
        return pending.find() ? Integer.parseInt(pending.group(1)) : 0;
    }
}
