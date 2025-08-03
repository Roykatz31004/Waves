package com.example.waves2.beach;

import com.example.waves2.MainActivity;

import java.util.List;

public interface BeachDataCallback {
    void onDataReady(List<MainActivity.BeachWaveData> data);
}
