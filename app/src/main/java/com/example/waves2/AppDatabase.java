package com.example.waves2;

import androidx.room.Database;
import androidx.room.RoomDatabase;

import com.example.waves2.beach.Beach;
import com.example.waves2.beach.BeachDao;
import com.example.waves2.club.Club;
import com.example.waves2.club.ClubDao;
import com.example.waves2.shop.Shop;
import com.example.waves2.shop.ShopDao;

@Database(entities = {Beach.class, Club.class, Shop.class}, version = 2)
public abstract class AppDatabase extends RoomDatabase {
    public abstract BeachDao beachDao();
    public abstract ClubDao clubDao();  // ✅ lowercase
    public abstract ShopDao shopDao();
}
