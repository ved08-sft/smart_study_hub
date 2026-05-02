package com.example.smart_study_hub;

public class Task {
    public String name;
    public int urgency;
    public int importance;
    public double duration; // in hours
    public boolean isCompleted;
    public String assignedSlot;

    public Task() {}

    public Task(String name, int urgency, int importance, double duration) {
        this.name = name;
        this.urgency = urgency;
        this.importance = importance;
        this.duration = duration;
        this.isCompleted = false;
    }
}
