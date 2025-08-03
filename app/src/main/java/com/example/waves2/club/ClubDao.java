package com.example.waves2.club;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface ClubDao {
    @Insert
    void insertAll(List<Club> clubs);

    @Query("SELECT * FROM surf_clubs WHERE beach_id = :beachId")
    List<Club> getClubsForBeach(int beachId);

    @Query("SELECT * FROM surf_clubs WHERE beach_id = :beachId AND can_rent_boards = 1")
    List<Club> getClubsByRental(int beachId);

    @Query("SELECT * FROM surf_clubs WHERE beach_id = :beachId AND is_shop = 1")
    List<Club> getClubsByShop(int beachId);
}
