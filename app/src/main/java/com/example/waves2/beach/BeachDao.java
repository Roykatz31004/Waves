// dao/BeachDao.java
package com.example.waves2.beach;// model/com.example.waves2.beach.Beach.java

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.example.waves2.beach.Beach;

import java.util.List;

@Dao
public interface BeachDao {

    @Insert
    void insertAll(List<Beach> beaches);

    @Query("SELECT * FROM beaches")
    List<Beach> getAll();

    @Query("SELECT * FROM beaches WHERE city = :city")
    List<Beach> getByCity(String city);
}
