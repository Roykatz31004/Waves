package com.example.waves2;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.room.Room;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.waves2.beach.Beach;
import com.example.waves2.R;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.TimeUnit;

public class WaveAlertWorker extends Worker {

    private AppDatabase db;

    public WaveAlertWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
        db = Room.databaseBuilder(context, AppDatabase.class, "beach-database")
                .allowMainThreadQueries()
                .build();
    }

    @NonNull
    @Override
    public Result doWork() {
        Log.d("WaveAlertWorker", "Do Work");

        List<Beach> beaches = db.beachDao().getAll();

        String favoriteBeachName = getUserFavoriteBeach();
        if (favoriteBeachName != null) {
            Beach favoriteBeach = null;
            for (Beach b : beaches) {
                if (b.beach_name.equalsIgnoreCase(favoriteBeachName)) {
                    favoriteBeach = b;
                    break;
                }
            }
            if (favoriteBeach != null) {
                Log.d("WaveAlertWorker", "User has favorite beach: " + favoriteBeachName);
                processBeach(favoriteBeach);
                return Result.success();
            }
        }

        // No favorite set - do aggregate analysis
        Log.d("WaveAlertWorker", "No favorite beach set - analyzing all beaches");
        aggregateAndNotify(beaches);


        return Result.success();
    }

    private String getUserFavoriteBeach() {
        SharedPreferences prefs = getApplicationContext().getSharedPreferences("app_prefs", Context.MODE_PRIVATE);
        return prefs.getString("surfSpot", null);
    }

    private void processBeach(Beach beach) {
        try {
            Log.d("WaveAlertWorker", "Checking beach: " + beach.beach_name);

            String marineUrl = String.format(
                    Locale.US,
                    "https://marine-api.open-meteo.com/v1/marine?latitude=%f&longitude=%f&hourly=wave_height,wave_direction,wave_period,wind_wave_peak_period,wind_wave_direction&timezone=Asia%%2FJerusalem",
                    beach.latitude, beach.longitude
            );
            JSONObject marineData = fetchJson(marineUrl);
            JSONObject hourly = marineData.getJSONObject("hourly");
            JSONArray times = hourly.getJSONArray("time");
            JSONArray waveHeights = hourly.getJSONArray("wave_height");

            String weatherUrl = String.format(
                    Locale.US,
                    "https://api.open-meteo.com/v1/forecast?latitude=%f&longitude=%f&hourly=temperature_2m,weathercode,relative_humidity_2m,cloudcover,rain&daily=sunrise,sunset&timezone=Asia%%2FJerusalem",
                    beach.latitude, beach.longitude
            );
            JSONObject weatherData = fetchJson(weatherUrl);
            String todaySunset = weatherData.getJSONObject("daily").getJSONArray("sunset").getString(0);

            Map<String, List<Float>> dailyWaveMap = new HashMap<>();
            SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US);
            SimpleDateFormat dayFormat = new SimpleDateFormat("EEEE", Locale.US);

            for (int i = 0; i < times.length(); i++) {
                String timestamp = times.getString(i);
                float height = (float) waveHeights.getDouble(i);

                Date parsedDate = inputFormat.parse(timestamp);
                if (parsedDate == null) continue;

                String dayOfWeek = dayFormat.format(parsedDate);
                dailyWaveMap.computeIfAbsent(dayOfWeek, k -> new ArrayList<>()).add(height);
            }

            Map<String, Float> dailyAverages = new HashMap<>();
            for (Map.Entry<String, List<Float>> entry : dailyWaveMap.entrySet()) {
                float sum = 0f;
                for (float h : entry.getValue()) sum += h;
                float avg = sum / entry.getValue().size();
                dailyAverages.put(entry.getKey(), avg);
            }

            weekendSwellAlert(beach.beach_name, dailyAverages);
            Log.d("Alerts","Creating Alerts");
            if (isMorning()) {
                morningForecastAlert(beach.beach_name, times, waveHeights);
            } else {
                afternoonBestWindowAlert(beach.beach_name, times, waveHeights);
                sunsetTimeAlert(beach.beach_name, todaySunset, times, waveHeights);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void aggregateAndNotify(List<Beach> beaches) {
        int goodCount = 0;
        int total = 0;

        for (Beach beach : beaches) {
            try {
                String marineUrl = String.format(
                        Locale.US,
                        "https://marine-api.open-meteo.com/v1/marine?latitude=%f&longitude=%f&hourly=wave_height&timezone=Asia%%2FJerusalem",
                        beach.latitude, beach.longitude
                );
                JSONObject marineData = fetchJson(marineUrl);
                JSONObject hourly = marineData.getJSONObject("hourly");
                JSONArray times = hourly.getJSONArray("time");
                JSONArray waveHeights = hourly.getJSONArray("wave_height");

                if (analyzeForGoodWaves(times, waveHeights)) {
                    goodCount++;
                }

                total++;

            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        if (goodCount == 0) {
            Log.d("WaveAlertWorker", "No good waves found across any beaches.");
            return;
        }

        String message;
        if (goodCount > total * 0.4) {
            message = String.format(Locale.US, "Good waves at most beaches (%d/%d) 🌊🤙", goodCount, total);
        } else if (goodCount <= 2) {
            message = String.format(Locale.US, "A few beaches have good waves (%d) — check the app! 🌊", goodCount);
        } else {
            message = String.format(Locale.US, "Good waves at %d beaches nearby!", goodCount);
        }

        showNotification("Surf Alert", message);
    }

    private boolean analyzeForGoodWaves(JSONArray times, JSONArray waveHeights) throws Exception {
        Calendar now = Calendar.getInstance();
        now.add(Calendar.HOUR_OF_DAY, 6);
        Date cutoff = now.getTime();

        SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US);

        float sum = 0f;
        int count = 0;
        for (int i = 0; i < times.length(); i++) {
            Date d = inputFormat.parse(times.getString(i));
            if (d != null && d.before(cutoff)) {
                sum += (float) waveHeights.getDouble(i);
                count++;
            }
        }

        if (count == 0) return false;
        float avg = sum / count;
        return avg > 0.4f;
    }

    private JSONObject fetchJson(String apiUrl) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(apiUrl).openConnection();
        conn.setRequestMethod("GET");
        BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
        StringBuilder result = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) result.append(line);
        reader.close();
        return new JSONObject(result.toString());
    }

    private void weekendSwellAlert(String beachName, Map<String, Float> dailyAverages) {
        float overallSum = 0f;
        for (float v : dailyAverages.values()) overallSum += v;
        float overallAvg = overallSum / dailyAverages.size();

        String peakDay = null;
        float peakValue = -1f;
        for (Map.Entry<String, Float> entry : dailyAverages.entrySet()) {
            if (entry.getValue() > peakValue) {
                peakValue = entry.getValue();
                peakDay = entry.getKey();
            }
        }

        if (peakValue > overallAvg + 0.3f && peakValue > 0.8f) {
            String message = String.format(
                    Locale.US,
                    "%s is forecast for big waves! Avg ~%.1fm — plan your surf 🏄",
                    peakDay,
                    peakValue
            );
            showNotification(beachName, message);
        }
    }

    private boolean isMorning() {
        Calendar now = Calendar.getInstance();
        int hour = now.get(Calendar.HOUR_OF_DAY);
        return hour >= 5 && hour <= 11;
    }

    private void morningForecastAlert(String beachName, JSONArray times, JSONArray waveHeights) throws Exception {
        Calendar now = Calendar.getInstance();
        now.add(Calendar.HOUR_OF_DAY, 6);
        Date cutoff = now.getTime();

        SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US);

        float sum = 0f;
        int count = 0;
        for (int i = 0; i < times.length(); i++) {
            Date d = inputFormat.parse(times.getString(i));
            if (d != null && d.before(cutoff)) {
                sum += (float) waveHeights.getDouble(i);
                count++;
            }
        }
        if (count > 0 && sum / count > 0.4f) {
            String msg = String.format(
                    Locale.US,
                    "Good waves this morning at %s! ~%.1fm — grab your board!",
                    beachName,
                    sum / count
            );
            showNotification(beachName, msg);
        }
    }

    private void afternoonBestWindowAlert(String beachName, JSONArray times, JSONArray waveHeights) throws Exception {
        Calendar now = Calendar.getInstance();
        int currentHour = now.get(Calendar.HOUR_OF_DAY);
        if (currentHour >= 18) {
            // Too late to alert about 3–6 pm window
            return;
        }

        SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US);
        Calendar cal = Calendar.getInstance();
        int currentDay = cal.get(Calendar.DAY_OF_YEAR);

        float sum = 0f;
        int count = 0;
        for (int i = 0; i < times.length(); i++) {
            Date d = inputFormat.parse(times.getString(i));
            if (d != null) {
                cal.setTime(d);
                if (cal.get(Calendar.DAY_OF_YEAR) == currentDay) {
                    int hour = cal.get(Calendar.HOUR_OF_DAY);
                    if (hour >= 15 && hour <= 18) {
                        sum += (float) waveHeights.getDouble(i);
                        count++;
                    }
                }
            }
        }
        if (count > 0 && sum / count > 0.4f) {
            String msg = String.format(
                    Locale.US,
                    "Best surf window today at %s: 3–6 pm ~%.1fm.",
                    beachName,
                    sum / count
            );
            showNotification(beachName, msg);
        }
    }


    private void sunsetTimeAlert(String beachName, String sunset, JSONArray times, JSONArray waveHeights) throws Exception {
        SimpleDateFormat sunsetFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US);
        Date sunsetDate = sunsetFormat.parse(sunset);
        if (sunsetDate == null) return;

        Calendar now = Calendar.getInstance();
        long diffMillis = sunsetDate.getTime() - now.getTimeInMillis();
        long diffHours = diffMillis / (1000 * 60 * 60);

        if (diffHours >= 2 && diffHours <= 4) {
            SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US);
            for (int i = 0; i < times.length(); i++) {
                Date d = inputFormat.parse(times.getString(i));
                if (d != null && Math.abs(d.getTime() - now.getTimeInMillis()) < 2 * 60 * 60 * 1000) {
                    float height = (float) waveHeights.getDouble(i);
                    if (height > 0.6f) {
                        String msg = String.format(
                                Locale.US,
                                "Good waves now at %s! ~%.1fm, %d hours left till sunset. Go surf!",
                                beachName,
                                height,
                                diffHours
                        );
                        showNotification(beachName, msg);
                        break;
                    }
                }
            }
        }
    }

    private void showNotification(String title, String message) {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(getApplicationContext(), "wave_alerts")
                .setSmallIcon(R.mipmap.wave_icon_round)
                .setContentTitle(title)
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);

        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(getApplicationContext());
        if (ActivityCompat.checkSelfPermission(this.getApplicationContext(), Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        notificationManager.notify((int) System.currentTimeMillis(), builder.build());
    }
}
