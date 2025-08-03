package com.example.waves2;

import android.annotation.SuppressLint;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Locale;

public class HourStatAdapter extends RecyclerView.Adapter<HourStatAdapter.HourViewHolder> {

    private final List<MainActivity.HourStat> stats;

    public HourStatAdapter(List<MainActivity.HourStat> stats) {
        this.stats = stats;
    }

    @NonNull
    @Override
    public HourViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_hour_stat, parent, false);
        return new HourViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HourViewHolder holder, int position) {
        MainActivity.HourStat stat = stats.get(position);
        holder.timeText.setText(stat.time);
        int rounded_height = Math.round(stat.maxHeight*100 / 10f) * 10;
        float rounded_height_float = (float)rounded_height;

        holder.deltaText.setText(String.format(Locale.US, "%.0f - %.0f cm", Math.max(rounded_height_float - 20 , 0), rounded_height_float));
        new WaveClassifier().classifyWaveHeight(((rounded_height_float - 20)+rounded_height_float)/200,holder.wave_type);
        holder.windDirImage.setRotation((stat.windDirection + 180) % 360);
    }

    @Override
    public int getItemCount() {
        return stats.size();
    }

    static class HourViewHolder extends RecyclerView.ViewHolder {
        TextView timeText, deltaText, wave_type;
        ImageView windDirImage;

        HourViewHolder(@NonNull View itemView) {
            super(itemView);
            timeText = itemView.findViewById(R.id.timeText);
            deltaText = itemView.findViewById(R.id.wave_classification);
            wave_type = itemView.findViewById(R.id.wave_type);
            windDirImage = itemView.findViewById(R.id.windArrow);
        }
    }
    public static class WaveClassifier {

        @SuppressLint("SetTextI18n")
        public void classifyWaveHeight(double heightMeters, TextView textView) {
            if (heightMeters < 0.5) {
                textView.setText("Ankle");
                textView.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#22C728"))); // Green
            } else if (heightMeters < 0.9) {
                textView.setText("Knee");
                textView.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#CDDC39"))); // Lime/Yellow-Green
            } else if (heightMeters < 1.2) {
                textView.setText("Waist");
                textView.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#FFC107"))); // Amber
            } else if (heightMeters < 1.5) {
                textView.setText("Chest");
                textView.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#FF5722"))); // Deep Orange
            } else if (heightMeters < 1.8) {
                textView.setText("Shoulder");
                textView.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#F44336"))); // Red
            } else if (heightMeters < 2.1) {
                textView.setText("Head");
                textView.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#D50000"))); // Darker Red
            } else {
                textView.setText("Overhead");
                textView.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#B71C1C"))); // Very Dark Red
            }

        }
    }

}
