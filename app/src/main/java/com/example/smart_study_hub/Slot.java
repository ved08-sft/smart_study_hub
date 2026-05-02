package com.example.smart_study_hub;

public class Slot {
    public int startMinutes;
    public int endMinutes;

    public Slot(int startMinutes, int endMinutes) {
        this.startMinutes = startMinutes;
        this.endMinutes = endMinutes;
    }

    public int getDuration() {
        return endMinutes - startMinutes;
    }
}
