package com.example.waves2;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

public class OnBoardingActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
        boolean isSignedUp = prefs.getBoolean("isSignedUp", false);

        if (isSignedUp) {
            // Skip onboarding, go directly to main
            startActivity(new Intent(this, MainActivity2.class));
            finish();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_on_boarding);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom);
            return insets;
        });

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        FloatingActionButton nextButton = findViewById(R.id.floatingActionButton);
        nextButton.setOnClickListener(v -> {
            EditText firstName = findViewById(R.id.editTextText2);
            EditText lastName = findViewById(R.id.editTextText);

            if (!firstName.getText().toString().isEmpty() && !lastName.getText().toString().isEmpty()) {
                // Save first and last name if needed
                prefs.edit()
                        .putBoolean("isSignedUp", true)
                        .putString("firstName", firstName.getText().toString())
                        .putString("lastName", lastName.getText().toString())
                        .apply();

                // Go to Step 2 activity
                Intent intent = new Intent(OnBoardingActivity.this, OnBoardingDetailedActivity.class);
                startActivity(intent);
                finish(); // Optional: prevent going back to signup
            } else {
                Toast.makeText(this, "Please enter both names", Toast.LENGTH_SHORT).show();
            }
        });
    }
}