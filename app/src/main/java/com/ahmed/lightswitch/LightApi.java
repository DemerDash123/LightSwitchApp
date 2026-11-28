package com.ahmed.lightswitch;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Talks to the ESP8266 light switch bot over Wi-Fi. */
public final class LightApi {

    public interface Callback {
        /** ok=false means the board could not be reached. */
        void onResult(boolean ok, boolean lightOn, int timerSeconds);
    }

    private static final String PREFS = "light_prefs";
    private static final String KEY_ADDRESS = "address";
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private LightApi() {}

    public static String getAddress(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_ADDRESS, "");
    }

    public static void setAddress(Context c, String address) {
        String a = address.trim();
        if (a.endsWith("/")) a = a.substring(0, a.length() - 1);
        if (!a.isEmpty() && !a.startsWith("http://") && !a.startsWith("https://")) a = "http://" + a;
        SharedPreferences.Editor e = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit();
        e.putString(KEY_ADDRESS, a);
        e.apply();
    }

    /** path examples: "/on", "/off", "/toggle", "/status", "/timer?min=15" */
    public static void send(Context context, String path, Callback cb) {
        final String base = getAddress(context.getApplicationContext());
        EXECUTOR.execute(() -> {
            boolean ok = false, on = false;
            int timer = 0;
            if (!base.isEmpty()) {
                HttpURLConnection conn = null;
                try {
                    conn = (HttpURLConnection) new URL(base + path).openConnection();
                    conn.setConnectTimeout(4000);
                    conn.setReadTimeout(6000);   // the servo takes ~1 s to move
                    conn.setUseCaches(false);
                    if (conn.getResponseCode() == 200) {
                        StringBuilder sb = new StringBuilder();
                        try (BufferedReader r = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                            String line;
                            while ((line = r.readLine()) != null) sb.append(line);
                        }
                        JSONObject j = new JSONObject(sb.toString());
                        on = j.optBoolean("on", false);
                        timer = j.optInt("timerSeconds", 0);
                        ok = true;
                    }
                } catch (Exception ignored) {
                    ok = false;
                } finally {
                    if (conn != null) conn.disconnect();
                }
            }
            final boolean fOk = ok, fOn = on;
            final int fTimer = timer;
            if (cb != null) MAIN.post(() -> cb.onResult(fOk, fOn, fTimer));
        });
    }
}
