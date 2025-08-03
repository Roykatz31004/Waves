package com.example.waves2;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.database.DataSetObserver;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.SpinnerAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.room.Room;
import androidx.viewpager2.widget.ViewPager2;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class MainActivity2 extends AppCompatActivity {

    private FusedLocationProviderClient fusedLocationClient;
    private AppDatabase db;
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1001;

    private WavePage wavePage;
    private BeachPage beachPage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    "wave_alerts",
                    "Wave Alerts",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            channel.setDescription("Alerts for waves, swell, temperature conditions");
            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(channel);
        }


        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);


        handle_permissions();
        handle_db();
        handle_ui();


        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom);
            return insets;
        });

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }


        PeriodicWorkRequest waveAlertRequest = new PeriodicWorkRequest.Builder(
                WaveAlertWorker.class,
                15, TimeUnit.MINUTES
        ).build();

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "WaveAlertWork",                            // unique name for this work
                ExistingPeriodicWorkPolicy.KEEP,            // keep existing work if it's already scheduled
                waveAlertRequest
        );

//        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
//                "WaveCheck",
//                ExistingPeriodicWorkPolicy.KEEP,
//                workRequest
//        );



    }

    private void handle_permissions() {
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_REQUEST_CODE);

        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        2001);
            }
        }
    }

    private void handle_db() {
        db = Room.databaseBuilder(
                getApplicationContext(),
                AppDatabase.class, "beach-database"
        ).allowMainThreadQueries().build();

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

    private void handle_ui() {
        SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
        String firstName = prefs.getString("firstName", "Surfer");

// Set greeting text
        TextView greetingText = findViewById(R.id.textView2);
        greetingText.setText("Hi, " + firstName);

        ViewPager2 main_pager = this.findViewById(R.id.view_pager_2);
        main_pager.setOrientation(ViewPager2.ORIENTATION_VERTICAL);
        main_pager.setPageTransformer((page, position) -> {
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
        main_pager.setOverScrollMode(View.OVER_SCROLL_NEVER);

        this.wavePage = new WavePage(MainActivity2.this);
        this.beachPage = new BeachPage(MainActivity2.this);

        LinearLayout tabWaves = findViewById(R.id.waves_liner);
        LinearLayout tabBeach = findViewById(R.id.beach_linear);

        tabWaves.setOnClickListener(v -> {
            wavePage.wave_page_focus();
        });

        tabBeach.setOnClickListener(v -> {
            beachPage.beach_page_focus();
        });

        wavePage.wave_page_focus();

    }

    public class BeachPage {

        private final ViewPager2 main_pager;
        private final Context context;
        private Spinner sortSpinner;

        private LinearLayout linear_spinner;

        private boolean sortDescending = true;
        private ImageButton sortDirectionButton;

        public BeachPage(Context context) {
            this.context = context;
            this.main_pager = findViewById(R.id.view_pager_2);
            this.sortSpinner = ((MainActivity2) context).findViewById(R.id.beach_sort_spinner);
            this.linear_spinner = ((MainActivity2) context).findViewById(R.id.spinner_linear);
            this.sortDirectionButton = ((MainActivity2) context).findViewById(R.id.sortDirectionButton);
            sortDescending = true; // default
        }
        private void sortAndDisplay(List<MainActivity.BeachWaveData> data, int sortType, boolean descending) {
            Comparator<MainActivity.BeachWaveData> comparator = null;

            switch (sortType) {
                case 0: // Distance
                    comparator = Comparator.comparingDouble(MainActivity.BeachWaveData::getDistance);
                    break;
                case 1: // Temperature
                    comparator = Comparator.comparingDouble(MainActivity.BeachWaveData::getTemperature);
                    break;
                case 2: // Wave Height
                    comparator = Comparator.comparingDouble(MainActivity.BeachWaveData::getWaveHeight);
                    break;
                case 3: // Wind Direction
                    comparator = Comparator.comparingInt(MainActivity.BeachWaveData::getWindDirection);
                    break;
            }

            if (comparator != null) {
                if (descending) {
                    comparator = comparator.reversed();
                }
                data.sort(comparator);
            }

            BeachWaveAdapter updatedAdapter = new BeachWaveAdapter(context, data);
            main_pager.setAdapter(updatedAdapter);
        }
        private void fetchAllBeachesWaveData(List<Beach> beaches, double userLat, double userLon) {
            new Thread(() -> {
                List<MainActivity.BeachWaveData> liveData = new ArrayList<>();

                for (Beach beach : beaches) {
                    try {
                        URL url = new URL("https://marine-api.open-meteo.com/v1/marine?latitude=" +
                                beach.latitude + "&longitude=" + beach.longitude +
                                "&hourly=wave_height,wave_direction,wave_period,wind_wave_peak_period,wind_wave_direction," +
                                "swell_wave_height,swell_wave_direction,swell_wave_period"+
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
                                "&hourly=temperature_2m,weathercode,relative_humidity_2m,cloudcover,rain" +
                                "&daily=sunrise,sunset" +
                                "&timezone=Asia%2FJerusalem");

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

                        JSONArray rainArray = hourlyWeather.getJSONArray("rain");
                        JSONArray cloudArray = hourlyWeather.getJSONArray("cloudcover");
                        float rain = (float) rainArray.getDouble(0);
                        float cloudCover = (float) cloudArray.getDouble(0);

                        float temperature = (float) hourlyWeather.getJSONArray("temperature_2m").getDouble(0);
                        int humidity = (int) hourlyWeather.getJSONArray("relative_humidity_2m").getInt(0);
                        int weathercode = (int) hourlyWeather.getJSONArray("weathercode").getInt(0);

                        JSONObject dailyWeather = weatherJson.getJSONObject("daily");
                        String sunrise = dailyWeather.getJSONArray("sunrise").getString(0);
                        String sunset = dailyWeather.getJSONArray("sunset").getString(0);

                        System.out.println(userLat + "," + userLon + "," + beach.latitude + "," + beach.longitude);
                        float distance = haversine(userLat, userLon, beach.latitude, beach.longitude) / 1000f;


                        MainActivity.BeachWaveData data = new MainActivity.BeachWaveData(beach.beach_name, beach.city, latestWaveHeight, latestWindDir);
                        data.setDistance(distance);
                        data.setBeachId(beach.id);
                        data.setSwellHeight(swellHeight);
                        data.setSwellPeriod(swellPeriod);
                        data.setSwellDirection(swellDirection);
                        data.setTemperature(temperature);
                        data.setHumidity(humidity);
                        data.setWeatherCode(weathercode);
                        data.setLongitude(beach.longitude);
                        data.setLatitude(beach.latitude);
                        data.setRain(rain);
                        data.setCloudCover(cloudCover);
                        data.setSunrise(sunrise);
                        data.setSunset(sunset);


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

        private void showBeachData(List<MainActivity.BeachWaveData> data) {
            BeachWaveAdapter beachWaveAdapter = new BeachWaveAdapter(this.context, data);
            main_pager.setAdapter(beachWaveAdapter);
            main_pager.setVisibility(View.VISIBLE);

            ArrayAdapter<String> sortAdapter = new ArrayAdapter<>(
                    context,
                    R.layout.spinner_item_small,       // same as mySpinner
                    R.id.text1,                  // same TextView id inside spinner_item
                    new String[]{"Distance", "Temperature", "Wave Height", "Wind Direction"}
            );
            sortAdapter.setDropDownViewResource(R.layout.spinner_item2); // same dropdown layout
            sortSpinner.setAdapter(new DynamicWidthAdapterWrapper(sortSpinner, sortAdapter));

            linear_spinner.setVisibility(View.VISIBLE);

// Default: sort by distance
            data.sort(Comparator.comparingDouble(MainActivity.BeachWaveData::getDistance));

            sortSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    sortAndDisplay(data, position, sortDescending);
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) {}
            });

            sortDirectionButton.setOnClickListener(v -> {
                sortDescending = !sortDescending;
                int selectedSort = sortSpinner.getSelectedItemPosition();

                // update image
                sortDirectionButton.setImageResource(
                        sortDescending ? R.drawable.baseline_arrow_downward_24 : R.drawable.outline_arrow_upward_24
                );

                // re-sort
                sortAndDisplay(data, selectedSort, sortDescending);
            });




        }
        public void beach_page_focus() {
            LinearLayout tabWaves = findViewById(R.id.waves_liner);
            LinearLayout tabBeach = findViewById(R.id.beach_linear);

            TextView textWaves = findViewById(R.id.tabWaves);
            TextView textBeach = findViewById(R.id.tabBeach);

            ImageView imageWaves = findViewById(R.id.waves_icon);
            ImageView imageBeach = findViewById(R.id.beach_icon);

            LinearLayout main_tab = findViewById(R.id.linearLayout2);

            Spinner beach_selection = findViewById(R.id.mySpinner);

            textWaves.setTextColor(Color.BLACK);
            tabWaves.setBackground(ContextCompat.getDrawable(getBaseContext(), R.drawable.unmarked_tab));

            textBeach.setTextColor(Color.parseColor("#2196F3"));
            tabBeach.setBackground(ContextCompat.getDrawable(getBaseContext(), R.drawable.marked_atb));

            imageWaves.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#000000")));
            imageBeach.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#2196F3")));

            this.main_pager.setVisibility(View.GONE);
            beach_selection.setVisibility(View.GONE);
            ConstraintLayout.LayoutParams layoutParams =
                    (ConstraintLayout.LayoutParams) main_pager.getLayoutParams();
            layoutParams.topToBottom = R.id.spinner_linear;
            main_pager.setLayoutParams(layoutParams);

            main_tab.setBackground(ContextCompat.getDrawable(getBaseContext(), R.drawable.chart_area_white));

            AppDatabase db = Room.databaseBuilder(
                    getApplicationContext(),
                    AppDatabase.class, "beach-database"
            ).allowMainThreadQueries().build();

            List<Beach> beaches = db.beachDao().getAll();
            if (ActivityCompat.checkSelfPermission(this.context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this.context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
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
        }
    }

    public class WavePage {
        public Spinner beach_selection;
        private final Context context;
        private final ViewPager2 main_pager;

        private ChartPagerAdapter chartPagerAdapter;

        public WavePage(Context context) {
            this.context = context;
            this.beach_selection = findViewById(R.id.mySpinner);
            this.main_pager = findViewById(R.id.view_pager_2);
            this.setup_spinner();

        }

        public void wave_page_focus() {
            LinearLayout tabWaves = findViewById(R.id.waves_liner);
            LinearLayout tabBeach = findViewById(R.id.beach_linear);

            TextView textWaves = findViewById(R.id.tabWaves);
            TextView textBeach = findViewById(R.id.tabBeach);

            ImageView imageWaves = findViewById(R.id.waves_icon);
            ImageView imageBeach = findViewById(R.id.beach_icon);

            LinearLayout main_tab = findViewById(R.id.linearLayout2);

            this.main_pager.setAdapter(chartPagerAdapter);

            textWaves.setTextColor(Color.parseColor("#2196F3"));
            tabWaves.setBackground(ContextCompat.getDrawable(getBaseContext(), R.drawable.marked_atb));

            textBeach.setTextColor(Color.BLACK);
            tabBeach.setBackground(ContextCompat.getDrawable(getBaseContext(), R.drawable.unmarked_tab));

            imageWaves.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#2196F3")));
            imageBeach.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#000000")));

            this.beach_selection.setVisibility(View.VISIBLE);
            findViewById(R.id.spinner_linear).setVisibility(View.GONE);

            // Re-anchor pager top to mySpinner
            ConstraintLayout.LayoutParams params =
                    (ConstraintLayout.LayoutParams) main_pager.getLayoutParams();
            params.topToBottom = R.id.mySpinner;
            main_pager.setLayoutParams(params);

            main_tab.setBackground(ContextCompat.getDrawable(getBaseContext(), R.drawable.chart_area));
        }

        public void setup_spinner() {
            List<Beach> beaches = db.beachDao().getAll(); // Fetch from DB
            ArrayAdapter<Beach> adapter = new ArrayAdapter<Beach>(
                    context,
                    R.layout.spinner_item,
                    R.id.text1,
                    beaches
            );
            adapter.setDropDownViewResource(R.layout.spinner_item2);
            beach_selection.setAdapter(adapter);

            beach_selection.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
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
        }

        private void fetchWaveData(double latitude, double longitude) {
            new Thread(() -> {
                try {
                    // Build API URL
                    String apiUrl = String.format(
                            Locale.US,
                            "https://marine-api.open-meteo.com/v1/marine?latitude=%f&longitude=%f&hourly=wave_height,wave_direction,wave_period,wind_wave_peak_period,wind_wave_direction&timezone=Asia%%2FJerusalem",
                            latitude, longitude
                    );
                    HttpURLConnection conn = (HttpURLConnection) new URL(apiUrl).openConnection();
                    conn.setRequestMethod("GET");

                    // Read response
                    BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder result = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        result.append(line);
                    }
                    reader.close();

                    // Parse JSON
                    JSONObject hourly = new JSONObject(result.toString()).getJSONObject("hourly");
                    JSONArray times = hourly.getJSONArray("time");
                    JSONArray waveHeights = hourly.getJSONArray("wave_height");
                    JSONArray waveDirections = hourly.getJSONArray("wave_direction");
                    JSONArray windDirections = hourly.getJSONArray("wind_wave_direction");

                    // Initialize structures
                    Map<String, List<MainActivity.HourStat>> dayToHourStats = new LinkedHashMap<>();
                    Map<String, List<Float>> dayToHeights = new LinkedHashMap<>();

                    SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US);
                    SimpleDateFormat outputTime = new SimpleDateFormat("HH:mm", Locale.US);
                    SimpleDateFormat dayFormat = new SimpleDateFormat("EEEE", Locale.US);

                    // Process hourly data
                    for (int i = 1; i < times.length(); i++) {
                        String time = times.getString(i);
                        String dayKey = time.split("T")[0];

                        float prevHeight = (float) waveHeights.getDouble(i - 1);
                        float currHeight = (float) waveHeights.getDouble(i);
                        float delta = currHeight - prevHeight;

                        float minHeight = Math.min(currHeight, prevHeight);
                        float maxHeight = Math.max(currHeight, prevHeight);

                        int waveDir = (int) waveDirections.getDouble(i);
                        int windDir = (int) windDirections.getDouble(i);

                        Date parsed = inputFormat.parse(time);
                        if (parsed == null) continue;

                        String hourStr = outputTime.format(parsed);
                        int hour = Integer.parseInt(hourStr.split(":")[0]);

                        // Only include every 3 hours
                        if (hour % 4 == 0) {
                            dayToHourStats
                                    .computeIfAbsent(dayKey, k -> new ArrayList<>())
                                    .add(new MainActivity.HourStat(hourStr, minHeight, maxHeight, waveDir, windDir));
                        }

                        dayToHeights.computeIfAbsent(dayKey, k -> new ArrayList<>()).add(currHeight);
                    }

                    // Prepare output data
                    List<MainActivity.DayWaveData> dayAverages = new ArrayList<>();
                    List<MainActivity.DayStatsPage> dayStatsPages = new ArrayList<>();

                    for (String date : dayToHourStats.keySet()) {
                        Date parsed = inputFormat.parse(date + "T00:00");
                        if (parsed == null) continue;

                        String dayName = dayFormat.format(parsed);
                        List<Float> heights = dayToHeights.get(date);

                        float avg = 0f;
                        for (float h : heights) avg += h;
                        avg /= heights.size();

                        dayAverages.add(new MainActivity.DayWaveData(dayName, avg));
                        dayStatsPages.add(new MainActivity.DayStatsPage(dayName, dayToHourStats.get(date)));
                    }

                    // Update UI
                    runOnUiThread(() -> setupPager(dayAverages, dayStatsPages));

                } catch (Exception e) {
                    runOnUiThread(() ->
                            Toast.makeText(this.context, "Failed to load wave data", Toast.LENGTH_SHORT).show()
                    );
                }
            }).start();
        }

        private void setupPager(List<MainActivity.DayWaveData> dayAverages, List<MainActivity.DayStatsPage> statPages) {
            chartPagerAdapter = new ChartPagerAdapter(this.context, dayAverages, statPages);
            main_pager.setAdapter(chartPagerAdapter);
        }


    }
    public class DynamicWidthAdapterWrapper implements SpinnerAdapter {
        private final SpinnerAdapter baseAdapter;
        private final Spinner spinner;

        public DynamicWidthAdapterWrapper(Spinner spinner, SpinnerAdapter adapter) {
            this.spinner = spinner;
            this.baseAdapter = adapter;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            // Force the selected position
            return baseAdapter.getView(spinner.getSelectedItemPosition(), convertView, parent);
        }

        @Override
        public View getDropDownView(int position, View convertView, ViewGroup parent) {
            return baseAdapter.getDropDownView(position, convertView, parent);
        }

        // Delegate all other methods
        @Override public int getCount() { return baseAdapter.getCount(); }
        @Override public Object getItem(int position) { return baseAdapter.getItem(position); }
        @Override public long getItemId(int position) { return baseAdapter.getItemId(position); }
        @Override public int getItemViewType(int position) { return baseAdapter.getItemViewType(position); }
        @Override public int getViewTypeCount() { return baseAdapter.getViewTypeCount(); }
        @Override public boolean hasStableIds() { return baseAdapter.hasStableIds(); }
        @Override public boolean isEmpty() { return baseAdapter.isEmpty(); }
        @Override public void registerDataSetObserver(DataSetObserver observer) { baseAdapter.registerDataSetObserver(observer); }
        @Override public void unregisterDataSetObserver(DataSetObserver observer) { baseAdapter.unregisterDataSetObserver(observer); }
    }

}

