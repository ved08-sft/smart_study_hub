package com.example.smart_study_hub;

import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.work.Data;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import com.example.smart_study_hub.databinding.ActivityPlannerBinding;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import java.util.Calendar;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class PlannerActivity extends AppCompatActivity {

    private ActivityPlannerBinding binding;
    private PlannerViewModel viewModel;
    private TaskAdapter taskAdapter;
    private TodoAdapter todoAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPlannerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(PlannerViewModel.class);

        setupRecyclerViews();
        observeViewModel();

        binding.addSlotBtn.setOnClickListener(v -> showTimePicker());
        binding.addTaskBtn.setOnClickListener(v -> showAddTaskSheet());
        binding.generateListBtn.setOnClickListener(v -> viewModel.generateTodoList());
        binding.endSessionBtn.setOnClickListener(v -> showEndSessionDialog());
    }

    private void setupRecyclerViews() {
        binding.tasksRv.setLayoutManager(new LinearLayoutManager(this));
        taskAdapter = new TaskAdapter(viewModel.getTaskQueue().getValue());
        binding.tasksRv.setAdapter(taskAdapter);

        binding.todoRv.setLayoutManager(new LinearLayoutManager(this));
        todoAdapter = new TodoAdapter(viewModel.getTodoList().getValue(), this::handleTaskCompletion);
        binding.todoRv.setAdapter(todoAdapter);
    }

    private void observeViewModel() {
        viewModel.getSlots().observe(this, this::updateSlotsUI);
        viewModel.getTaskQueue().observe(this, tasks -> {
            taskAdapter = new TaskAdapter(tasks);
            binding.tasksRv.setAdapter(taskAdapter);
        });
        viewModel.getTodoList().observe(this, todoTasks -> {
            todoAdapter = new TodoAdapter(todoTasks, this::handleTaskCompletion);
            binding.todoRv.setAdapter(todoAdapter);
            binding.endSessionBtn.setVisibility(todoTasks.isEmpty() ? View.GONE : View.VISIBLE);
        });
    }

    private void updateSlotsUI(List<Slot> slots) {
        binding.slotsChipGroup.removeAllViews();
        for (Slot slot : slots) {
            Chip chip = new Chip(this);
            String timeText = formatTime(slot.startMinutes) + " - " + formatTime(slot.endMinutes);
            chip.setText(timeText);
            chip.setCloseIconVisible(true);
            binding.slotsChipGroup.addView(chip);
            
            scheduleNotification(slot);
        }
    }

    private void scheduleNotification(Slot slot) {
        Calendar now = Calendar.getInstance();
        int nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        int delay = slot.startMinutes - nowMinutes;

        if (delay > 0) {
            Data inputData = new Data.Builder()
                    .putString("slot_info", formatTime(slot.startMinutes) + " - " + formatTime(slot.endMinutes))
                    .build();

            OneTimeWorkRequest workRequest = new OneTimeWorkRequest.Builder(NotificationWorker.class)
                    .setInitialDelay(delay, TimeUnit.MINUTES)
                    .setInputData(inputData)
                    .build();

            WorkManager.getInstance(this).enqueue(workRequest);
        }
    }

    private void showTimePicker() {
        Calendar calendar = Calendar.getInstance();
        new TimePickerDialog(this, (view1, startHour, startMinute) -> {
            new TimePickerDialog(this, (view2, endHour, endMinute) -> {
                int startMins = startHour * 60 + startMinute;
                int endMins = endHour * 60 + endMinute;
                if (endMins > startMins) {
                    viewModel.addSlot(new Slot(startMins, endMins));
                }
            }, startHour, startMinute, false).show();
        }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), false).show();
    }

    private void showAddTaskSheet() {
        AddTaskBottomSheet sheet = new AddTaskBottomSheet(task -> viewModel.addTask(task));
        sheet.show(getSupportFragmentManager(), "AddTask");
    }

    private void handleTaskCompletion(Task task, boolean isChecked) {
        if (isChecked && !task.isCompleted) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Mark Task Complete")
                    .setMessage(R.string.mark_complete_confirm)
                    .setPositiveButton(R.string.yes, (dialog, which) -> {
                        task.isCompleted = true;
                        String uid = FirebaseAuth.getInstance().getUid();
                        PointsManager.getInstance().addPoints(this, uid, 3.0);
                        HistoryManager.getInstance().updateTaskStats(uid, 1, 0);
                    })
                    .setNegativeButton(R.string.no, (dialog, which) -> {
                        todoAdapter.notifyDataSetChanged();
                    })
                    .show();
        }
    }

    private void showEndSessionDialog() {
        List<Task> currentTodo = viewModel.getTodoList().getValue();
        if (currentTodo == null) return;
        
        long incompleteCount = currentTodo.stream().filter(t -> !t.isCompleted).count();
        new MaterialAlertDialogBuilder(this)
                .setTitle("End Session")
                .setMessage(incompleteCount + " tasks incomplete. Deduct " + (incompleteCount * 1.5) + " points?")
                .setPositiveButton("Confirm", (dialog, which) -> {
                    String uid = FirebaseAuth.getInstance().getUid();
                    PointsManager.getInstance().deductPoints(uid, incompleteCount * 1.5);
                    HistoryManager.getInstance().updateTaskStats(uid, 0, (int) incompleteCount);
                    finish();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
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
