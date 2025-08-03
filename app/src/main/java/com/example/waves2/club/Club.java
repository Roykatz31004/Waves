package com.example.waves2.club;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import com.example.waves2.beach.Beach;

@Entity(
        tableName = "surf_clubs",
        foreignKeys = @ForeignKey(
                entity = Beach.class,
                parentColumns = "id",
                childColumns = "beach_id",
                onDelete = ForeignKey.CASCADE
        ),
        indices = @Index("beach_id")
)
public class Club {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public int beach_id;
    public String name;
    public String phone;
    public String website;
    public int is_shop;
    public int can_rent_boards;
    public String opening_hour;
    public String closing_hour;

    public Club(int beach_id, String name, String phone, String website, int is_shop, int can_rent_boards, String opening_hour, String closing_hour) {
        this.beach_id = beach_id;
        this.name = name;
        this.phone = phone;
        this.website = website;
        this.is_shop = is_shop;
        this.can_rent_boards = can_rent_boards;
        this.opening_hour = opening_hour;
        this.closing_hour = closing_hour;
    }
}