package com.example.waves2.beach;// model/com.example.waves2.beach.Beach.java
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "beaches")
public class Beach {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public String area;
    public String city;
    public String beach_name;
    public double latitude;
    public double longitude;

    public Beach(String area, String city, String beach_name, double latitude, double longitude) {
        this.area = area;
        this.city = city;
        this.beach_name = beach_name;
        this.latitude = latitude;
        this.longitude = longitude;
    }
    @Override
    public String toString() {
        return beach_name + ", " + city;
    }
}
