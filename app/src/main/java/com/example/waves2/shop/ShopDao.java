package com.example.waves2.shop;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface ShopDao {
    @Insert
    void insertAll(List<Shop> shops);

    @Query("SELECT * FROM shops WHERE beach_id = :beachId")
    List<Shop> getShopsForBeach(int beachId);
}
