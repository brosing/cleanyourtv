package com.gathin.tvhome;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;

/** The current temperature and sky from Open-Meteo (no account), read at most every 30 minutes on a background thread. */
final class WeatherFetcher {
    private static final long REFRESH_MS = 30 * 60_000L, RETRY_MS = 5 * 60_000L;
    private final String url;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable changed;
    private volatile String summary = "";
    private long nextTry;
    private boolean busy;

    WeatherFetcher(double lat, double lon, Runnable changed) {
        url = String.format(Locale.US, "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f"
                + "&current=temperature_2m,weather_code&timezone=auto", lat, lon);
        this.changed = changed;
    }

    /** "24°C ☁", or empty until the first reading arrives. */
    String summary() { return summary; }

    /** Called with the clock's tick: starts a read when one is due. */
    void refreshIfDue() {
        long now = System.currentTimeMillis();
        if (busy || now < nextTry) return;
        busy = true;
        nextTry = now + RETRY_MS;
        new Thread(() -> {
            HttpURLConnection c = null;
            try {
                c = (HttpURLConnection) new URL(url).openConnection();
                c.setConnectTimeout(8000);
                c.setReadTimeout(8000);
                StringBuilder body = new StringBuilder();
                try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream()))) {
                    String line;
                    while ((line = r.readLine()) != null) body.append(line);
                }
                JSONObject current = new JSONObject(body.toString()).getJSONObject("current");
                String text = Math.round(current.getDouble("temperature_2m")) + "\u00B0C " + symbol(current.getInt("weather_code"));
                summary = text;
                nextTry = System.currentTimeMillis() + REFRESH_MS;
                main.post(changed);
            } catch (Exception ignored) {
                // Offline or the service is down: keep the last reading and try again in a few minutes.
            } finally {
                if (c != null) c.disconnect();
                busy = false;
            }
        }, "weather").start();
    }

    /** WMO weather code to a simple symbol that the TV's font has. */
    static String symbol(int code) {
        if (code == 0) return "\u2600";
        if (code == 1 || code == 2) return "\u26C5";
        if (code == 3) return "\u2601";
        if (code == 45 || code == 48) return "\u2601";
        if (code >= 51 && code <= 67) return "\u2602";
        if (code >= 71 && code <= 77 || code == 85 || code == 86) return "\u2744";
        if (code >= 80 && code <= 82) return "\u2602";
        if (code >= 95) return "\u26A1";
        return "\u2601";
    }
}
