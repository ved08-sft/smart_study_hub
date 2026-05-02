package com.example.smart_study_hub;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

public class PlannerViewModel extends ViewModel {
    private final MutableLiveData<List<Slot>> slots = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<Task>> taskQueue = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<Task>> todoList = new MutableLiveData<>(new ArrayList<>());

    public LiveData<List<Slot>> getSlots() { return slots; }
    public LiveData<List<Task>> getTaskQueue() { return taskQueue; }
    public LiveData<List<Task>> getTodoList() { return todoList; }

    public void addSlot(Slot slot) {
        List<Slot> current = slots.getValue();
        if (current != null) {
            current.add(slot);
            slots.setValue(current);
        }
    }

    public void addTask(Task task) {
        List<Task> current = taskQueue.getValue();
        if (current != null) {
            current.add(task);
            taskQueue.setValue(current);
        }
    }

    public void generateTodoList() {
        List<Task> currentTasks = taskQueue.getValue();
        List<Slot> currentSlots = slots.getValue();
        if (currentTasks == null || currentSlots == null) return;

        PriorityQueue<Task> queue = new PriorityQueue<>((a, b) -> {
            if (b.urgency != a.urgency) return b.urgency - a.urgency;
            if (b.importance != a.importance) return b.importance - a.importance;
            return Double.compare(b.duration, a.duration);
        });

        queue.addAll(currentTasks);

        List<Task> result = new ArrayList<>();
        List<Slot> availableSlots = new ArrayList<>();
        for (Slot s : currentSlots) availableSlots.add(new Slot(s.startMinutes, s.endMinutes));

        while (!queue.isEmpty() && !availableSlots.isEmpty()) {
            Task task = queue.poll();
            double remainingMinutes = task.duration * 60;
            StringBuilder assignedText = new StringBuilder();

            for (int i = 0; i < availableSlots.size() && remainingMinutes > 0; i++) {
                Slot slot = availableSlots.get(i);
                int slotDuration = slot.getDuration();

                if (slotDuration > 0) {
                    int taken = (int) Math.min(slotDuration, remainingMinutes);
                    int start = slot.startMinutes;
                    int end = start + taken;
                    
                    assignedText.append(formatTime(start)).append("-").append(formatTime(end)).append(" ");
                    
                    slot.startMinutes = end;
                    remainingMinutes -= taken;
                }
            }
            task.assignedSlot = assignedText.toString().trim();
            result.add(task);
        }
        todoList.setValue(result);
    }

    private String formatTime(int totalMinutes) {
        int hours = totalMinutes / 60;
        int mins = totalMinutes % 60;
        String period = hours >= 12 ? "PM" : "AM";
        int h = hours % 12;
        if (h == 0) h = 12;
        return String.format("%d:%02d %s", h, mins, period);
    }
}
