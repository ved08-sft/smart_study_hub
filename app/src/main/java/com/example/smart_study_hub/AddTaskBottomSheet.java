package com.example.smart_study_hub;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.example.smart_study_hub.databinding.BottomSheetAddTaskBinding;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

public class AddTaskBottomSheet extends BottomSheetDialogFragment {

    private BottomSheetAddTaskBinding binding;
    private OnTaskAddedListener listener;

    public interface OnTaskAddedListener {
        void onTaskAdded(Task task);
    }

    public AddTaskBottomSheet(OnTaskAddedListener listener) {
        this.listener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = BottomSheetAddTaskBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.addToQueueBtn.setOnClickListener(v -> {
            String name = binding.taskNameEt.getText().toString().trim();
            int urgency = (int) binding.urgencySlider.getValue();
            int importance = (int) binding.importanceSlider.getValue();
            String durationStr = binding.durationEt.getText().toString().trim();

            if (name.isEmpty() || durationStr.isEmpty()) {
                return;
            }

            double duration = Double.parseDouble(durationStr);
            listener.onTaskAdded(new Task(name, urgency, importance, duration));
            dismiss();
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
