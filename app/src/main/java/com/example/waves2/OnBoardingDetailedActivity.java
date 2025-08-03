package com.example.waves2;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Spinner;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.room.Room;

import com.example.waves2.beach.Beach;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;

public class OnBoardingDetailedActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_on_boarding_detailed);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom);
            return insets;
        });

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        Spinner spinner = findViewById(R.id.board_spinner);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                getApplicationContext(),
                R.layout.spinner_item3,
                R.id.text1,
                new String[]{"Soft", "Fun Board"}
        );
        adapter.setDropDownViewResource(R.layout.spinner_item2);
        spinner.setAdapter(adapter);

        Spinner board_height = findViewById(R.id.board_height);
        ArrayAdapter<String> adapter2 = new ArrayAdapter<>(
                getApplicationContext(),
                R.layout.spinner_item3,
                R.id.text1,
                new String[]{"4'10\"", "4'11\"",
                        "5'0\"", "5'1\"", "5'2\"", "5'3\"", "5'4\"", "5'5\"",
                        "5'6\"", "5'7\"", "5'8\"", "5'9\"", "5'10\"", "5'11\"",
                        "6'0\"", "6'1\"", "6'2\"", "6'3\"", "6'4\"", "6'5\"", "6'6\"", "6'7\""}
        );
        adapter2.setDropDownViewResource(R.layout.spinner_item2);
        board_height.setAdapter(adapter2);

        Spinner skill_level = findViewById(R.id.skill_level);
        ArrayAdapter<String> adapter3 = new ArrayAdapter<>(
                getApplicationContext(),
                R.layout.spinner_item3,
                R.id.text1,
                new String[]{"Beginner", "Intermediate", "Advanced"}
        );
        adapter3.setDropDownViewResource(R.layout.spinner_item2);
        skill_level.setAdapter(adapter3);

        // Wave Height Spinner (40–120+ cm)
        Spinner waveHeightSpinner = findViewById(R.id.wave_height_spinner);
        List<String> waveOptions = new ArrayList<>();
        for (int i = 40; i <= 120; i += 10) {
            waveOptions.add(i + " cm");
        }
        waveOptions.set(waveOptions.size() - 1, "120 cm+");

        ArrayAdapter<String> waveAdapter = new ArrayAdapter<>(
                getApplicationContext(),
                R.layout.spinner_item3,
                R.id.text1,
                waveOptions
        );
        waveAdapter.setDropDownViewResource(R.layout.spinner_item2);
        waveHeightSpinner.setAdapter(waveAdapter);

        // Surf Time Spinner
        Spinner surfTimeSpinner = findViewById(R.id.surf_time_spinner);
        ArrayAdapter<String> timeAdapter = new ArrayAdapter<>(
                getApplicationContext(),
                R.layout.spinner_item3,
                R.id.text1,
                new String[]{"Morning", "Afternoon", "Evening"}
        );
        timeAdapter.setDropDownViewResource(R.layout.spinner_item2);
        surfTimeSpinner.setAdapter(timeAdapter);

        // Units Spinner
        Spinner unitsSpinner = findViewById(R.id.units_spinner);
        ArrayAdapter<String> unitsAdapter = new ArrayAdapter<>(
                getApplicationContext(),
                R.layout.spinner_item3,
                R.id.text1,
                new String[]{"Metric (meters)", "Imperial (feet)"}
        );
        unitsAdapter.setDropDownViewResource(R.layout.spinner_item2);
        unitsSpinner.setAdapter(unitsAdapter);

        // Favorite Surf Spot Spinner (load from DB)
        Spinner spotSpinner = findViewById(R.id.surf_spot);

        AppDatabase db = Room.databaseBuilder(
                        getApplicationContext(),
                        AppDatabase.class,
                        "beach-database"  // must match the .db file name
                )
                .createFromAsset("beach-database.db")  // path inside assets/
                .allowMainThreadQueries()
                .build();



        List<Beach> beachList = db.beachDao().getAll();
        List<String> beachNames = new ArrayList<>();
        for (Beach b : beachList) {
            beachNames.add(b.beach_name); // Or use b.getBeachName() if available
        }

        ArrayAdapter<String> beachAdapter = new ArrayAdapter<>(
                getApplicationContext(),
                R.layout.spinner_item3,
                R.id.text1,
                beachNames
        );
        beachAdapter.setDropDownViewResource(R.layout.spinner_item2);
        spotSpinner.setAdapter(beachAdapter);

        FloatingActionButton nextButton = findViewById(R.id.floatingActionButton2);
        nextButton.setOnClickListener(v -> {
            Spinner boardTypeSpinner = findViewById(R.id.board_spinner);
            Spinner boardHeightSpinner = findViewById(R.id.board_height);
            Spinner skillLevelSpinner = findViewById(R.id.skill_level);
            Spinner waveHeightSpinner2 = findViewById(R.id.wave_height_spinner);
            Spinner surfTimeSpinner2 = findViewById(R.id.surf_time_spinner);
            Spinner unitsSpinner2 = findViewById(R.id.units_spinner);
            Spinner surfSpotSpinner = findViewById(R.id.surf_spot);

            // Get values
            String boardType = boardTypeSpinner.getSelectedItem().toString();
            String boardHeight = boardHeightSpinner.getSelectedItem().toString();
            String skillLevel = skillLevelSpinner.getSelectedItem().toString();
            String waveHeight = waveHeightSpinner2.getSelectedItem().toString();
            String surfTime = surfTimeSpinner2.getSelectedItem().toString();
            String units = unitsSpinner2.getSelectedItem().toString();
            String surfSpot = surfSpotSpinner.getSelectedItem().toString();

            // Save to SharedPreferences
            SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
            prefs.edit()
                    .putString("boardType", boardType)
                    .putString("boardHeight", boardHeight)
                    .putString("skillLevel", skillLevel)
                    .putString("waveHeight", waveHeight)
                    .putString("surfTime", surfTime)
                    .putString("units", units)
                    .putString("surfSpot", surfSpot)
                    .apply();

            // Go to MainActivity2
            Intent intent = new Intent(OnBoardingDetailedActivity.this, MainActivity2.class);
            startActivity(intent);
            finish(); // Optional to prevent back navigation
        });
    }
}
