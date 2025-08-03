package com.example.waves2;

import android.content.Context;
import android.content.res.Resources;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.style.RelativeSizeSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import androidx.room.Room;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.MapView;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

public class BeachWaveAdapter extends RecyclerView.Adapter<BeachWaveAdapter.BeachViewHolder> {

    private final Context context;
    private final List<MainActivity.BeachWaveData> beachWaveList;

    public BeachWaveAdapter(Context context, List<MainActivity.BeachWaveData> beachWaveList) {
        this.context = context;
        this.beachWaveList = beachWaveList;
    }

    @NonNull
    @Override
    public BeachViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_beach_wave, parent, false);
        return new BeachViewHolder(view);
    }

    public SpannableString short_end(String text, int index){
        SpannableString spannable = new SpannableString(text);

// Make the last character (C) smaller
        spannable.setSpan(
                new RelativeSizeSpan(0.6f), // 60% of original size
                text.length() + index,      // Start index of 'C'
                text.length(),          // End index
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        );
        return spannable;
    }

    @Override
    public void onBindViewHolder(@NonNull BeachViewHolder holder, int position) {
        MainActivity.BeachWaveData data = beachWaveList.get(position);

        holder.mapView.onCreate(null); // Already OK
        holder.mapView.onResume();     // Triggers rendering

        holder.beachName.setText(data.getBeach());
        holder.cityName.setText(data.getCity());
        holder.waveHeight.setText(short_end(((int) (data.getWaveHeight()*100) + "Cm"),-2));
        holder.windDirection.setText(getCompassDirection(data.getWindDirection()));
        holder.temperature.setText(short_end((int) data.getTemperature() + "°C",-2));
        holder.wind_image.setRotation(((data.getWindDirection() + 180) % 360)-90f);
        holder.distance.setText(short_end(((int) data.getDistance() + "Km"),-2));

        SimpleDateFormat isoFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US);
        isoFormat.setTimeZone(TimeZone.getTimeZone("Asia/Jerusalem"));

        try {
            Date now = new Date();
            Date sunriseTime = isoFormat.parse(data.getSunrise());
            Date sunsetTime = isoFormat.parse(data.getSunset());

            long remainingMillis;
            if (now.before(sunriseTime)) {
                // Before sunrise → full daylight interval is ahead
                remainingMillis = sunsetTime.getTime() - sunriseTime.getTime();
            } else if (now.before(sunsetTime)) {
                // Between sunrise and sunset → remaining time
                remainingMillis = sunsetTime.getTime() - now.getTime();
            } else {
                // After sunset → no daylight left
                remainingMillis = 0;
            }

            long hours = remainingMillis / (1000 * 60 * 60);
            long minutes = (remainingMillis / (1000 * 60)) % 60;

            String timeLeft = String.format(Locale.US, "%d:%02d", hours, minutes)+"H";
            holder.light_hours.setText(short_end(timeLeft,-1));

        } catch (Exception e) {

            e.printStackTrace();
        }

        holder.mapView.getMapAsync(googleMap -> {
            LatLng latLng = new LatLng(data.getLatitude(), data.getLongitude());
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(latLng, 14));
            googleMap.addMarker(new MarkerOptions().position(latLng).title(data.getBeach()));
        });

        holder.scrollView.post(() -> {
            Resources res = context.getResources();
            float density = res.getDisplayMetrics().density;

            // Total padding and margins: ConstraintLayout padding (16dp * 2) + ScrollView margin (10dp * 2)
            int totalSidePadding = (int) ((16 + 10) * 2 * density);

            // Divider space (2 dividers × 11dp including margin)
            int totalDividerSpace = (int) (2 * 11 * density);

            int screenWidth = Resources.getSystem().getDisplayMetrics().widthPixels;
            int availableWidth = screenWidth - totalSidePadding - totalDividerSpace;

            int itemCount = 3;
            int itemWidth = availableWidth / itemCount;

            for (int i = 0; i < holder.scrollContent.getChildCount(); i++) {
                View child = holder.scrollContent.getChildAt(i);
                if (child instanceof LinearLayout) {
                    ViewGroup.LayoutParams params = child.getLayoutParams();
                    params.width = itemWidth;
                    child.setLayoutParams(params);
                }
            }
        });

        int beachId = data.getBeachId(); // ✅ Must be populated

        holder.scrollView.getViewTreeObserver().addOnScrollChangedListener(() -> {
            int scrollX = holder.scrollView.getScrollX();
            int scrollWidth = holder.scrollView.getWidth();
            int contentWidth = holder.scrollContent.getWidth();

            if (contentWidth <= scrollWidth) {
                // Content fits, no scroll
                holder.leftArrow.setVisibility(View.GONE);
                holder.rightArrow.setVisibility(View.GONE);
            } else if (scrollX == 0) {
                // At start
                holder.leftArrow.setVisibility(View.GONE);
                holder.rightArrow.setVisibility(View.VISIBLE);
            } else if (scrollX + scrollWidth >= contentWidth) {
                // At end
                holder.leftArrow.setVisibility(View.VISIBLE);
                holder.rightArrow.setVisibility(View.GONE);
            } else {
                // Middle
                holder.leftArrow.setVisibility(View.VISIBLE);
                holder.rightArrow.setVisibility(View.VISIBLE);
            }
        });


        new Thread(() -> {
            AppDatabase db = Room.databaseBuilder(
                    context.getApplicationContext(),
                    AppDatabase.class,
                    "beach-database"
            ).allowMainThreadQueries().build();  // or inject prebuilt DB

            boolean hasRental = !db.clubDao().getClubsByRental(beachId).isEmpty();
            boolean hasShop = !db.clubDao().getClubsByShop(beachId).isEmpty();

            // Update the view on the UI thread
            ((MainActivity2) context).runOnUiThread(() -> {
                if (!hasRental) {
                    // e.g., show an icon, or color indicator
                    holder.rentLinear.setVisibility(View.GONE);
                }
                else{
                    holder.rentLinear.setVisibility(View.VISIBLE);

                }

                if (!hasShop) {
                    holder.shopLinear.setVisibility(View.GONE);
                }else{
                    holder.shopLinear.setVisibility(View.VISIBLE);

                }
            });
        }).start();

    }

    @Override
    public int getItemCount() {
        return beachWaveList.size();
    }

    private String getCompassDirection(int degree) {
        String[] directions = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
        return directions[(int) Math.round(((double) degree % 360) / 45) % 8];
    }

    static class BeachViewHolder extends RecyclerView.ViewHolder {
        TextView beachName, cityName, waveHeight, windDirection, temperature,distance,light_hours;
        MapView mapView;
        ImageView wind_image;
        HorizontalScrollView scrollView;
        LinearLayout scrollContent,rentLinear,shopLinear;

        FrameLayout rightArrow, leftArrow;


        BeachViewHolder(@NonNull View itemView) {
            super(itemView);
            beachName = itemView.findViewById(R.id.beachName);
            cityName = itemView.findViewById(R.id.cityName);
            waveHeight = itemView.findViewById(R.id.waveHeight);
            windDirection = itemView.findViewById(R.id.wind_direction);
            temperature = itemView.findViewById(R.id.temperature);
            mapView = itemView.findViewById(R.id.mapView);
            wind_image = itemView.findViewById(R.id.wind_image);
            scrollView = itemView.findViewById(R.id.horizontalScrollView);
            scrollContent = itemView.findViewById(R.id.scroll_content);
            distance = itemView.findViewById(R.id.distance);
            light_hours = itemView.findViewById(R.id.sun_hours);
            rentLinear = itemView.findViewById(R.id.RentLinear);
            shopLinear = itemView.findViewById(R.id.ShopLinear);
            rightArrow = itemView.findViewById(R.id.right_arrow);
            leftArrow = itemView.findViewById(R.id.left_arrow);


        }
    }
}
