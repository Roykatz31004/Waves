package com.example.waves2;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.res.ResourcesCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.waves2.R;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ChartPagerAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_CHART = 0;
    private static final int TYPE_STATS  = 1;

    private final Context context;
    private final List<String> pageTexts;
    private final List<MainActivity.DayWaveData> dayAverages;

    private final List<MainActivity.DayStatsPage> dayStats;

    public ChartPagerAdapter(Context context, List<MainActivity.DayWaveData> dayAverages, List<MainActivity.DayStatsPage> dayStats) {
        this.context = context;
        this.dayAverages = dayAverages;
        this.dayStats = dayStats;
        this.pageTexts = new ArrayList<>(); // not used anymore
    }

    @Override
    public int getItemViewType(int position) {
        return (position == 0) ? TYPE_CHART : TYPE_STATS;
    }

    @Override
    public int getItemCount() {
        return 1 + dayStats.size(); // 1 chart + N stat pages
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(context);
        if (viewType == TYPE_CHART) {
            View view = inflater.inflate(R.layout.item_chart, parent, false);
            return new ChartViewHolder(view);
        } else {
            View view = inflater.inflate(R.layout.item_day_stats, parent, false);
            return new StatsViewHolder(view);
        }
    }


    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, @SuppressLint("RecyclerView") int position) {

        if (getItemViewType(position) == TYPE_CHART) {
            ChartViewHolder chartHolder = (ChartViewHolder) holder;

            // Replace chartData with dayAverages
            List<Entry> entries = new ArrayList<>();
            for (int i = 0; i < dayAverages.size(); i++) {
                entries.add(new Entry(i, dayAverages.get(i).average));
            }

            List<String> labels = new ArrayList<>();
            for (MainActivity.DayWaveData d : dayAverages) labels.add(d.day);

            LineDataSet dataSet = new LineDataSet(entries, "Avg Wave Height (m)");
            dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
            dataSet.setColor(Color.parseColor("#2196F3"));
            dataSet.setLineWidth(3f);
            dataSet.setCircleColor(Color.parseColor("#2196F3"));
            dataSet.setCircleRadius(4f);
            dataSet.setDrawFilled(true);
            dataSet.setFillColor(Color.parseColor("#BBDEFB"));
            dataSet.setFillAlpha(180);
            dataSet.setDrawValues(true);
            dataSet.setValueTextSize(12f);
            dataSet.setValueTextColor(Color.DKGRAY);
            dataSet.setValueFormatter(new ValueFormatter() {
                @Override
                public String getPointLabel(Entry entry) {
                    return Math.round(entry.getY() * 100) + "cm";
                }
            });

            LineData lineData = new LineData(dataSet);
            chartHolder.chart.setData(lineData);
            LineChart waveChart = chartHolder.chart;
            waveChart.getDescription().setEnabled(false);
            waveChart.setDrawGridBackground(false);
            waveChart.setDrawBorders(false);
            waveChart.getLegend().setEnabled(false);
            waveChart.getAxisLeft().setDrawAxisLine(false);
            waveChart.getAxisLeft().setDrawGridLines(false);
            waveChart.getAxisRight().setEnabled(false);
            waveChart.getAxisLeft().setEnabled(false);
            waveChart.getXAxis().setDrawAxisLine(false);
            waveChart.getXAxis().setDrawGridLines(false);
            waveChart.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
            waveChart.getXAxis().setGranularity(1f);
            waveChart.getXAxis().setAvoidFirstLastClipping(true);
            waveChart.getXAxis().setLabelCount(labels.size(), true);
            waveChart.getXAxis().setPosition(XAxis.XAxisPosition.TOP);
            XAxis xAxis = waveChart.getXAxis();
            xAxis.setDrawGridLines(true); // enables vertical separators
            xAxis.setGridColor(Color.parseColor("#EDA117")); // light gray lines
            waveChart.setExtraTopOffset(20f);     // Add space at the top
            waveChart.setExtraBottomOffset(10f);  // If X-axis gets cut off
            waveChart.setExtraLeftOffset(10f);    // Optional
            waveChart.setExtraRightOffset(10f);   // Optional
            waveChart.getAxisLeft().setDrawGridLines(false);
            waveChart.getAxisRight().setDrawGridLines(false);
            waveChart.getXAxis().setTextSize(14f);
            Typeface font = ResourcesCompat.getFont(((ChartViewHolder) holder).chart.getContext(), R.font.poppins);

            waveChart.getXAxis().setTypeface(font);
            waveChart.getAxisLeft().setTypeface(font);
            xAxis.setDrawAxisLine(false); // hides the top axis line itself

            xAxis.setGridLineWidth(1f);
            waveChart.getXAxis().setValueFormatter(new ValueFormatter() {
                @Override
                public String getFormattedValue(float value) {
                    int index = (int) value;
                    if (index >= 0 && index < labels.size()) {
                        return labels.get(index);
                    } else {
                        return "";
                    }
                }
            });

            waveChart.animateY(1000);
            waveChart.invalidate();
// Format X axis
//            XAxis xAxis = chartHolder.chart.getXAxis();
//            xAxis.setPosition(XAxis.XAxisPosition.TOP);
//            xAxis.setDrawGridLines(true);
//            xAxis.setGridColor(Color.parseColor("#EDA117"));
//            xAxis.setValueFormatter(new ValueFormatter() {
//                @Override
//                public String getFormattedValue(float value) {
//                    int index = (int) value;
//                    if (index >= 0 && index < labels.size()) {
//                        return labels.get(index);
//                    } else {
//                        return "";
//                    }
//                }
//            });
            chartHolder.chart.invalidate();

        } else {
            StatsViewHolder statsHolder = (StatsViewHolder) holder;
            MainActivity.DayStatsPage page = dayStats.get(position - 1);
            statsHolder.dayLabel.setText(page.day);

            HourStatAdapter statAdapter = new HourStatAdapter(page.hourStats);
            statsHolder.recyclerView.setLayoutManager(new LinearLayoutManager(context));
            statsHolder.recyclerView.setAdapter(statAdapter);
        }

    }

    static class ChartViewHolder extends RecyclerView.ViewHolder {
        LineChart chart;

        ChartViewHolder(View view) {
            super(view);
            chart = view.findViewById(R.id.waveChart);
        }
    }

    static class TextViewHolder extends RecyclerView.ViewHolder {
        TextView textView;

        TextViewHolder(View view) {
            super(view);
            textView = view.findViewById(R.id.pageText);
        }
    }
    static class StatsViewHolder extends RecyclerView.ViewHolder {
        TextView dayLabel;
        RecyclerView recyclerView;

        StatsViewHolder(View view) {
            super(view);
            dayLabel = view.findViewById(R.id.dayLabel);
            recyclerView = view.findViewById(R.id.hourStatsRecycler);
        }
    }
}