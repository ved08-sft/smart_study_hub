package com.example.smart_study_hub;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.smart_study_hub.databinding.ItemHistoryBinding;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.HistoryViewHolder> {

    private final List<Map<String, Object>> historyList;

    public HistoryAdapter(List<Map<String, Object>> historyList) {
        this.historyList = historyList;
    }

    @NonNull
    @Override
    public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemHistoryBinding binding = ItemHistoryBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new HistoryViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull HistoryViewHolder holder, int position) {
        holder.bind(historyList.get(position));
    }

    @Override
    public int getItemCount() {
        return historyList.size();
    }

    static class HistoryViewHolder extends RecyclerView.ViewHolder {
        private final ItemHistoryBinding binding;

        HistoryViewHolder(ItemHistoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Map<String, Object> dayData) {
            String date = (String) dayData.get("date");
            binding.dateTv.setText(date);

            long completed = getLong(dayData, "tasksCompleted");
            long incomplete = getLong(dayData, "tasksNotCompleted");
            double points = getDouble(dayData, "totalPointsBalance");
            binding.tasksCompletedTv.setText(String.valueOf(completed));
            binding.tasksMissedTv.setText(String.valueOf(incomplete));
            binding.pointsTv.setText(String.format("%.1f", points));

            List<String> uploads = (List<String>) dayData.get("uploads");
            if (uploads != null && !uploads.isEmpty()) {
                binding.uploadsTv.setText(String.join(", ", uploads));
            } else {
                binding.uploadsTv.setText("-");
            }

            Map<String, Object> downloads = (Map<String, Object>) dayData.get("uploadsDownloaded");
            if (downloads != null && !downloads.isEmpty()) {
                StringJoiner joiner = new StringJoiner(", ");
                for (Map.Entry<String, Object> entry : downloads.entrySet()) {
                    joiner.add(entry.getKey() + ": " + entry.getValue());
                }
                binding.downloadsTv.setText(joiner.toString());
            } else {
                binding.downloadsTv.setText("-");
            }
        }

        private long getLong(Map<String, Object> dayData, String key) {
            Object value = dayData.get(key);
            return value instanceof Number ? ((Number) value).longValue() : 0;
        }

        private double getDouble(Map<String, Object> dayData, String key) {
            Object value = dayData.get(key);
            return value instanceof Number ? ((Number) value).doubleValue() : 0.0;
        }
    }
}
