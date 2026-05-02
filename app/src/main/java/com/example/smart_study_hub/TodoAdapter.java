package com.example.smart_study_hub;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.smart_study_hub.databinding.ItemTodoBinding;
import java.util.List;

public class TodoAdapter extends RecyclerView.Adapter<TodoAdapter.TodoViewHolder> {

    private final List<Task> todoList;
    private final OnTodoClickListener listener;

    public interface OnTodoClickListener {
        void onTaskComplete(Task task, boolean isChecked);
    }

    public TodoAdapter(List<Task> todoList, OnTodoClickListener listener) {
        this.todoList = todoList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public TodoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemTodoBinding binding = ItemTodoBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new TodoViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull TodoViewHolder holder, int position) {
        holder.bind(todoList.get(position));
    }

    @Override
    public int getItemCount() {
        return todoList.size();
    }

    class TodoViewHolder extends RecyclerView.ViewHolder {
        private final ItemTodoBinding binding;

        TodoViewHolder(ItemTodoBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Task task) {
            binding.todoNameTv.setText(task.name);
            binding.todoSlotTv.setText(task.assignedSlot);
            binding.todoCheckBox.setChecked(task.isCompleted);
            binding.todoCheckBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
                listener.onTaskComplete(task, isChecked);
            });
        }
    }
}
