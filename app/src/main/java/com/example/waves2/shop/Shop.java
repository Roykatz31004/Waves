package com.example.waves2.shop;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import com.example.waves2.beach.Beach;

@Entity(tableName = "shops",
        foreignKeys = @ForeignKey(
                entity = Beach.class,
                parentColumns = "id",
                childColumns = "beach_id",
                onDelete = ForeignKey.CASCADE
        ),
        indices = @Index("beach_id"))
public class Shop {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public int beach_id;

    public String name;
    public String category; // rental, gear, etc.
    public String phone;

    public Shop(int beach_id, String name, String category, String phone) {
        this.beach_id = beach_id;
        this.name = name;
        this.category = category;
        this.phone = phone;
    }
}
