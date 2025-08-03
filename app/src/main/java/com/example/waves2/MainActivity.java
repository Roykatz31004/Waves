package com.example.waves2;

import android.Manifest;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.graphics.Color;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.room.Room;
import androidx.viewpager2.widget.ViewPager2;

import com.example.waves2.beach.Beach;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends AppCompatActivity {

    private ViewPager2 viewPager2;
    private ChartPagerAdapter chartPagerAdapter;
    private BeachWaveAdapter beachWaveAdapter;
    private LinearLayout main_linear;
    private Spinner spinner;
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1001;
    private FusedLocationProviderClient fusedLocationClient;
    private boolean as_location = false;
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                as_location = true;
            } else {
                Toast.makeText(this, "Location permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_REQUEST_CODE);
        } else {
            as_location = true;
        }
        
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        AppDatabase db = Room.databaseBuilder(
                getApplicationContext(),
                AppDatabase.class, "beach-database"
        ).allowMainThreadQueries().build();
        initDb(db);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom);
            return insets;
        });

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        Spinner spinner = findViewById(R.id.mySpinner);


        List<Beach> beaches = db.beachDao().getAll(); // Fetch from DB
        ArrayAdapter<Beach> adapter = new ArrayAdapter<>(
                this,
                R.layout.spinner_item,
                R.id.text1,
                beaches
        );
        adapter.setDropDownViewResource(R.layout.spinner_item2);
        spinner.setAdapter(adapter);


        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                Beach selectedBeach = (Beach) parent.getItemAtPosition(position);
                fetchWaveData(selectedBeach.latitude, selectedBeach.longitude);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Optional: handle no selection
            }
        });

        viewPager2 = findViewById(R.id.view_pager_2);
        viewPager2.setOrientation(ViewPager2.ORIENTATION_VERTICAL);
        viewPager2.setPageTransformer((page, position) -> {
            if (position < -1) {
                page.setAlpha(0f);
            } else if (position <= 0) {
                // Current page sliding out
                page.setAlpha(1f);
                page.setTranslationY(0f);
                page.setTranslationZ(0f);
            } else if (position <= 1) {
                // New page sliding in from bottom
                page.setAlpha(1 - position);
                page.setTranslationY(page.getHeight() * position);
                page.setTranslationZ(1); // Make sure it draws above
            } else {
                page.setAlpha(0f);
            }
        });
        viewPager2.setOverScrollMode(View.OVER_SCROLL_NEVER);


    }

    private void initDb(AppDatabase db) {
        if (db.beachDao().getAll().isEmpty()) {
            List<Beach> beachList = new ArrayList<>();
            beachList.add(new Beach("CENTER", "Herzliya", "Acadia", 32.170512, 34.797038));
            beachList.add(new Beach("CENTER", "Herzliya", "Zvulun", 32.168, 34.792));
            beachList.add(new Beach("CENTER", "Tel Aviv", "Hilton", 32.09046, 34.76945));
            beachList.add(new Beach("CENTER", "Tel Aviv", "Bugrashov", 32.077412, 34.7658));
            beachList.add(new Beach("CENTER", "Bat Yam", "Theo", 32.006494, 34.734413));
            db.beachDao().insertAll(beachList);
        }
    }

    private void fetchWaveData(double latitude, double longitude) {
        new Thread(() -> {
            try {
                URL url = new URL("https://marine-api.open-meteo.com/v1/marine?latitude=" + latitude + "&longitude=" + longitude + "&hourly=wave_height,wave_direction,wave_period,wind_wave_peak_period,wind_wave_direction&timezone=Asia%2FJerusalem");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder result = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    result.append(line);
                }
                reader.close();

                JSONObject json = new JSONObject(result.toString());
                JSONObject hourly = json.getJSONObject("hourly");

                JSONArray times = hourly.getJSONArray("time");
                JSONArray waveHeights = hourly.getJSONArray("wave_height");
                JSONArray waveDirections = hourly.getJSONArray("wave_direction");
                JSONArray windDirections = hourly.getJSONArray("wind_wave_direction");

                Map<String, List<HourStat>> dayToHourStats = new LinkedHashMap<>();
                Map<String, List<Float>> dayToHeights = new LinkedHashMap<>();

                SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US);
                SimpleDateFormat outputTime = new SimpleDateFormat("HH:mm", Locale.US);
                SimpleDateFormat dayFormat = new SimpleDateFormat("EEEE", Locale.US);

                for (int i = 1; i < times.length(); i++) {
                    String prevTime = times.getString(i - 1);
                    String time = times.getString(i);
                    String dayKey = time.split("T")[0];

                    float prevHeight = (float) waveHeights.getDouble(i - 1);
                    float currHeight = (float) waveHeights.getDouble(i);
                    int waveDir = (int) waveDirections.getDouble(i);
                    int windDir = (int) windDirections.getDouble(i);

                    float delta = currHeight - prevHeight;
                    float maxHeight = 0;
                    float minHeight = 0;
                    if (prevHeight > currHeight) {
                        maxHeight = prevHeight;
                        minHeight = currHeight;
                    } else {
                        maxHeight = currHeight;
                        minHeight = prevHeight;
                    }

                    Date parsed = inputFormat.parse(time);
                    String hourStr = outputTime.format(parsed);

                    // Only show stats every 3 hours
                    int hour = Integer.parseInt(hourStr.split(":")[0]);
                    if (hour % 3 == 0) {
                        dayToHourStats
                                .computeIfAbsent(dayKey, k -> new ArrayList<>())
                                .add(new HourStat(hourStr, minHeight, maxHeight, waveDir, windDir));
                    }

                    dayToHeights.computeIfAbsent(dayKey, k -> new ArrayList<>()).add(currHeight);
                }

                List<MainActivity.DayWaveData> dayAverages = new ArrayList<>();
                List<DayStatsPage> dayStatsPages = new ArrayList<>();

                for (String date : dayToHourStats.keySet()) {
                    Date parsed = inputFormat.parse(date + "T00:00");
                    String dayName = dayFormat.format(parsed);
                    List<Float> heights = dayToHeights.get(date);
                    float avg = 0f;
                    for (float h : heights) avg += h;
                    avg /= heights.size();

                    dayAverages.add(new DayWaveData(dayName, avg));
                    dayStatsPages.add(new DayStatsPage(dayName, dayToHourStats.get(date)));
                }

                runOnUiThread(() -> setupPager(dayAverages, dayStatsPages));

            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() ->
                        Toast.makeText(this, "Failed to load wave data", Toast.LENGTH_SHORT).show());
            }
        }).start();
        LinearLayout tabWaves = findViewById(R.id.waves_liner);
        LinearLayout tabBeach = findViewById(R.id.beach_linear);

        TextView textWaves = findViewById(R.id.tabWaves);
        TextView textBeach = findViewById(R.id.tabBeach);

        ImageView imageWaves = findViewById(R.id.waves_icon);
        ImageView imageBeach = findViewById(R.id.beach_icon);

        main_linear = findViewById(R.id.linearLayout2);
        spinner = findViewById(R.id.mySpinner);

        tabWaves.setOnClickListener(v -> {
            viewPager2.setAdapter(chartPagerAdapter);
            textWaves.setTextColor(Color.parseColor("#2196F3"));
            tabWaves.setBackground(ContextCompat.getDrawable(getBaseContext(), R.drawable.marked_atb));
            textBeach.setTextColor(Color.BLACK);
            tabBeach.setBackground(ContextCompat.getDrawable(getBaseContext(), R.drawable.unmarked_tab));
            spinner.setVisibility(View.VISIBLE);
            main_linear.setBackground(ContextCompat.getDrawable(getBaseContext(), R.drawable.chart_area));
            imageWaves.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#2196F3")));
            imageBeach.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#000000")));
        });

        tabBeach.setOnClickListener(v -> {
            textWaves.setTextColor(Color.BLACK);
            textBeach.setTextColor(Color.parseColor("#2196F3"));
            tabBeach.setBackground(ContextCompat.getDrawable(getBaseContext(), R.drawable.marked_atb));
            tabWaves.setBackground(ContextCompat.getDrawable(getBaseContext(), R.drawable.unmarked_tab));
            imageWaves.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#000000")));
            imageBeach.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#2196F3")));
            viewPager2.setVisibility(View.GONE);

            main_linear.setBackground(ContextCompat.getDrawable(getBaseContext(), R.drawable.chart_area_white));
            spinner.setVisibility(View.GONE);
            AppDatabase db = Room.databaseBuilder(
                    getApplicationContext(),
                    AppDatabase.class, "beach-database"
            ).allowMainThreadQueries().build();

            List<Beach> beaches = db.beachDao().getAll();
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                // TODO: Consider calling
                //    ActivityCompat#requestPermissions
                // here to request the missing permissions, and then overriding
                //   public void onRequestPermissionsResult(int requestCode, String[] permissions,
                //                                          int[] grantResults)
                // to handle the case where the user grants the permission. See the documentation
                // for ActivityCompat#requestPermissions for more details.
                return;
            }
            fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
                if (location != null) {
                    double userLat = location.getLatitude();
                    double userLon = location.getLongitude();
                    fetchAllBeachesWaveData(beaches,userLat,userLon );
                }
            });



        });
    }


    private void setupPager(List<DayWaveData> dayAverages, List<DayStatsPage> statPages) {
        chartPagerAdapter = new ChartPagerAdapter(this, dayAverages, statPages);
        viewPager2.setAdapter(chartPagerAdapter);
    }
    private void fetchAllBeachesWaveData(List<Beach> beaches,double userLat, double userLon) {
        new Thread(() -> {
            List<BeachWaveData> liveData = new ArrayList<>();

            for (Beach beach : beaches) {
                try {
                    URL url = new URL("https://marine-api.open-meteo.com/v1/marine?latitude=" +
                            beach.latitude + "&longitude=" + beach.longitude +
                            "&hourly=wave_height,wave_direction,wave_period,wind_wave_peak_period,wind_wave_direction," +
                            "swell_wave_height,swell_wave_direction,swell_wave_period" +
                            "&timezone=Asia%2FJerusalem");

                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("GET");

                    BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder result = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        result.append(line);
                    }
                    reader.close();

                    JSONObject json = new JSONObject(result.toString());
                    JSONObject hourly = json.getJSONObject("hourly");

                    JSONArray waveHeights = hourly.getJSONArray("wave_height");
                    JSONArray windDirections = hourly.getJSONArray("wind_wave_direction");
                    JSONArray swellHeights = hourly.getJSONArray("swell_wave_height");
                    JSONArray swellPeriods = hourly.getJSONArray("swell_wave_period");
                    JSONArray swellDirections = hourly.getJSONArray("swell_wave_direction");

                    float latestWaveHeight = (float) waveHeights.getDouble(0);
                    int latestWindDir = (int) windDirections.getDouble(0);
                    float swellHeight = (float) swellHeights.getDouble(0);
                    float swellPeriod = (float) swellPeriods.getDouble(0);
                    int swellDirection = (int) swellDirections.getDouble(0);

                    URL weatherUrl = new URL("https://api.open-meteo.com/v1/forecast?latitude=" +
                            beach.latitude + "&longitude=" + beach.longitude +
                            "&hourly=temperature_2m,weathercode,relative_humidity_2m&timezone=Asia%2FJerusalem");

                    HttpURLConnection weatherConn = (HttpURLConnection) weatherUrl.openConnection();
                    BufferedReader weatherReader = new BufferedReader(new InputStreamReader(weatherConn.getInputStream()));
                    StringBuilder weatherResult = new StringBuilder();
                    String weatherLine;
                    while ((weatherLine = weatherReader.readLine()) != null) {
                        weatherResult.append(weatherLine);
                    }
                    weatherReader.close();

                    JSONObject weatherJson = new JSONObject(weatherResult.toString());
                    JSONObject hourlyWeather = weatherJson.getJSONObject("hourly");

                    float temperature = (float) hourlyWeather.getJSONArray("temperature_2m").getDouble(0);
                    int humidity = (int) hourlyWeather.getJSONArray("relative_humidity_2m").getInt(0);
                    int weathercode = (int) hourlyWeather.getJSONArray("weathercode").getInt(0);

                    System.out.println(userLat+","+userLon+","+beach.latitude+","+beach.longitude);
                    float distance = haversine(userLat, userLon, beach.latitude, beach.longitude) / 1000f;


                    BeachWaveData data = new BeachWaveData(beach.beach_name, beach.city, latestWaveHeight, latestWindDir);
                    data.setDistance(distance);
                    data.setSwellHeight(swellHeight);
                    data.setSwellPeriod(swellPeriod);
                    data.setSwellDirection(swellDirection);
                    data.setTemperature(temperature);
                    data.setHumidity(humidity);
                    data.setWeatherCode(weathercode);
                    data.setLongitude(beach.longitude);
                    data.setLatitude(beach.latitude);
                    liveData.add(data);

                } catch (Exception e) {
                    e.printStackTrace();
                }
            }

            runOnUiThread(() -> showBeachData(liveData));
        }).start();
    }
    private float haversine(double lat1, double lon1, double lat2, double lon2) {
        final int R = 6371000; // Earth's radius in meters
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return (float) (R * c); // meters
    }

    private void showBeachData(List<BeachWaveData> data) {
        beachWaveAdapter = new BeachWaveAdapter(this, data);
        viewPager2.setAdapter(beachWaveAdapter);
        viewPager2.setVisibility(View.VISIBLE);
    }

    public static class HourStat {
        public String time;
        public float minHeight;
        public float maxHeight;
        public int waveDirection;
        public int windDirection;

        public HourStat(String time, float minHeight, float maxHeight, int waveDirection, int windDirection) {
            this.time = time;
            this.minHeight = minHeight;
            this.maxHeight = maxHeight;
            this.waveDirection = waveDirection;
            this.windDirection = windDirection;
        }
    }

    public static class DayStatsPage {
        public String day;
        public List<HourStat> hourStats;

        public DayStatsPage(String day, List<HourStat> hourStats) {
            this.day = day;
            this.hourStats = hourStats;
        }
    }

    public static class DayWaveData {
        public String day;
        public float average;

        public DayWaveData(String day, float average) {
            this.day = day;
            this.average = average;
        }
    }
    public static class BeachWaveData {
        private final String beach;
        private final String city;
        private final float waveHeight;
        private float windSpeed;
        private float tideHeight;
        private float uvIndex;

        private final int windDirection;
        private int beachId;  // 👈 Add this


        private float distance;

        // NEW FIELDS
        private float swellHeight;
        private float swellPeriod;
        private int swellDirection;
        private float temperature;
        private int humidity;
        private int weather_code;

        private double longitude;

        private double latitude;

        private float rain;
        private float cloudCover;
        private String sunrise;
        private String sunset;

        public BeachWaveData(String beach, String city, float waveHeight, int windDirection) {
            this.beach = beach;
            this.city = city;
            this.waveHeight = waveHeight;
            this.windDirection = windDirection;
        }

        public float getTideHeight() {
            return tideHeight;
        }

        public void setTideHeight(float tideHeight) {
            this.tideHeight = tideHeight;
        }

        public void setUvIndex(float uvIndex) {
            this.uvIndex = uvIndex;
        }

        public float getUvIndex() {
            return uvIndex;
        }

        public void setWindSpeed(float windSpeed) {
            this.windSpeed = windSpeed;
        }

        public float getWindSpeed() {
            return windSpeed;
        }

        // setters
        public void setDistance(float distance) { this.distance = distance; }
        public void setSwellHeight(float swellHeight) { this.swellHeight = swellHeight; }
        public void setSwellPeriod(float swellPeriod) { this.swellPeriod = swellPeriod; }
        public void setSwellDirection(int swellDirection) { this.swellDirection = swellDirection; }
        public void setTemperature(float temperature) { this.temperature = temperature; }
        public void setHumidity(int humidity) { this.humidity = humidity; }

        public void setWeatherCode(int weather_code) {
            this.weather_code = weather_code;
        }

        public double getLatitude() {
            return latitude;
        }

        public double getLongitude() {
            return longitude;
        }

        public void setLatitude(double latitude) {
            this.latitude = latitude;
        }

        public void setLongitude(double longitude) {
            this.longitude = longitude;
        }

        // getters
        public float getDistance() { return distance; }
        public float getSwellHeight() { return swellHeight; }
        public float getSwellPeriod() { return swellPeriod; }
        public int getSwellDirection() { return swellDirection; }
        public float getTemperature() { return temperature; }
        public int getHumidity() { return humidity; }

        public int getWeatherCode() { return weather_code; }

        public String getBeach() { return beach; }
        public String getCity() { return city; }
        public float getWaveHeight() { return waveHeight; }
        public int getWindDirection() { return windDirection; }

        public float getCloudCover() {
            return cloudCover;
        }

        public float getRain() {
            return rain;
        }

        public String getSunrise() {
            return sunrise;
        }

        public String getSunset() {
            return sunset;
        }
        public void setBeachId(int id) { this.beachId = id; }
        public int getBeachId() { return beachId; }

        public void setCloudCover(float cloudCover) {
            this.cloudCover = cloudCover;
        }

        public void setRain(float rain) {
            this.rain = rain;
        }

        public void setSunrise(String sunrise) {
            this.sunrise = sunrise;
        }

        public void setSunset(String sunset) {
            this.sunset = sunset;
        }
    }

}
