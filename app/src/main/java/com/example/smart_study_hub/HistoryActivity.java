package com.example.smart_study_hub;

import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ShareCompat;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.smart_study_hub.databinding.ActivityHistoryBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.StringJoiner;

public class HistoryActivity extends AppCompatActivity {

    private ActivityHistoryBinding binding;
    private FirebaseFirestore db;
    private String uid;
    private List<Map<String, Object>> historyList;
    private HistoryAdapter adapter;
    private final SimpleDateFormat dayFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityHistoryBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db = FirebaseFirestore.getInstance();
        uid = FirebaseAuth.getInstance().getUid();

        historyList = new ArrayList<>();
        adapter = new HistoryAdapter(historyList);
        binding.historyRv.setLayoutManager(new LinearLayoutManager(this));
        binding.historyRv.setAdapter(adapter);
        binding.historyRv.setLayoutAnimation(AnimationUtils.loadLayoutAnimation(this, R.anim.layout_slide_fade));
        applyDepthAnimation(binding.exportCsvBtn);

        fetchHistory();

        binding.exportCsvBtn.setOnClickListener(v -> exportToCSV());
    }

    private void fetchHistory() {
        db.collection("history").document(uid).collection("days")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    Map<String, Map<String, Object>> rowsByDate = new HashMap<>();
                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        Map<String, Object> data = doc.getData();
                        if (data != null) {
                            data.put("date", doc.getId());
                            rowsByDate.put(doc.getId(), data);
                        }
                    }
                    backfillUploadsAndRender(rowsByDate);
                })
                .addOnFailureListener(e -> {
                    binding.emptyHistoryTv.setText("History could not load: " + e.getMessage());
                    binding.emptyHistoryTv.setVisibility(View.VISIBLE);
                });
    }

    private void backfillUploadsAndRender(Map<String, Map<String, Object>> rowsByDate) {
        db.collection("notes")
                .whereEqualTo("uploaderId", uid)
                .get()
                .addOnSuccessListener(notesSnapshot -> {
                    for (DocumentSnapshot noteDoc : notesSnapshot) {
                        String date = getNoteDate(noteDoc);
                        Map<String, Object> row = getOrCreateRow(rowsByDate, date);
                        addUploadTitle(row, noteDoc.getString("title"));
                        addDownloadCount(row, noteDoc.getString("title"), getLong(noteDoc.getData(), "downloadCount"));
                    }
                    ensureTodayProfileRow(rowsByDate);
                })
                .addOnFailureListener(e -> ensureTodayProfileRow(rowsByDate));
    }

    private void ensureTodayProfileRow(Map<String, Map<String, Object>> rowsByDate) {
        db.collection("users").document(uid).get()
                .addOnSuccessListener(userDoc -> {
                    String today = dayFormat.format(new Date());
                    Map<String, Object> todayRow = getOrCreateRow(rowsByDate, today);
                    if (!todayRow.containsKey("tasksCompleted")) {
                        todayRow.put("tasksCompleted", getLong(userDoc.getData(), "tasksCompleted"));
                    }
                    if (!todayRow.containsKey("tasksNotCompleted")) {
                        todayRow.put("tasksNotCompleted", 0);
                    }
                    todayRow.put("totalPointsBalance", getDouble(userDoc.getData(), "points"));
                    persistRows(rowsByDate);
                    renderRows(rowsByDate);
                })
                .addOnFailureListener(e -> renderRows(rowsByDate));
    }

    private void persistRows(Map<String, Map<String, Object>> rowsByDate) {
        for (Map.Entry<String, Map<String, Object>> entry : rowsByDate.entrySet()) {
            Map<String, Object> row = new HashMap<>(entry.getValue());
            row.remove("date");
            db.collection("history").document(uid).collection("days").document(entry.getKey())
                    .set(row, SetOptions.merge());
        }
    }

    private void renderRows(Map<String, Map<String, Object>> rowsByDate) {
        historyList.clear();
        List<String> dates = new ArrayList<>(rowsByDate.keySet());
        Collections.sort(dates, Collections.reverseOrder());
        for (String date : dates) {
            Map<String, Object> row = rowsByDate.get(date);
            row.put("date", date);
            historyList.add(row);
        }
        adapter.notifyDataSetChanged();
        binding.historyRv.scheduleLayoutAnimation();
        binding.emptyHistoryTv.setVisibility(historyList.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private Map<String, Object> getOrCreateRow(Map<String, Map<String, Object>> rowsByDate, String date) {
        Map<String, Object> row = rowsByDate.get(date);
        if (row == null) {
            row = new HashMap<>();
            row.put("date", date);
            row.put("tasksCompleted", 0);
            row.put("tasksNotCompleted", 0);
            row.put("uploads", new ArrayList<String>());
            row.put("uploadsDownloaded", new HashMap<String, Object>());
            row.put("totalPointsBalance", 0.0);
            rowsByDate.put(date, row);
        }
        return row;
    }

    private String getNoteDate(DocumentSnapshot noteDoc) {
        Date uploadDate = noteDoc.getDate("uploadTimestamp");
        if (uploadDate != null) {
            return dayFormat.format(uploadDate);
        }
        Long timestamp = noteDoc.getLong("uploadTimestamp");
        if (timestamp != null) {
            return dayFormat.format(new Date(timestamp));
        }
        return dayFormat.format(new Date());
    }

    private void addUploadTitle(Map<String, Object> row, String title) {
        if (title == null || title.trim().isEmpty()) return;
        List<String> uploads = (List<String>) row.get("uploads");
        if (uploads == null) {
            uploads = new ArrayList<>();
            row.put("uploads", uploads);
        }
        if (!uploads.contains(title)) {
            uploads.add(title);
        }
    }

    private void addDownloadCount(Map<String, Object> row, String title, long count) {
        if (title == null || title.trim().isEmpty() || count <= 0) return;
        Map<String, Object> downloads = (Map<String, Object>) row.get("uploadsDownloaded");
        if (downloads == null) {
            downloads = new HashMap<>();
            row.put("uploadsDownloaded", downloads);
        }
        String key = title.replace(".", "_");
        if (!downloads.containsKey(key)) {
            downloads.put(key, count);
        }
    }

    private void exportToCSV() {
        StringBuilder csvData = new StringBuilder();
        csvData.append("Day,Tasks Completed,Tasks Not Completed,Uploads,Downloads on Uploads,Total Points\n");

        for (Map<String, Object> day : historyList) {
            String date = (String) day.get("date");
            long completed = getLong(day, "tasksCompleted");
            long incomplete = getLong(day, "tasksNotCompleted");
            double points = getDouble(day, "totalPointsBalance");
            List<String> uploads = (List<String>) day.get("uploads");
            String uploadsStr = uploads != null ? String.join(" | ", uploads) : "";
            Map<String, Object> downloads = (Map<String, Object>) day.get("uploadsDownloaded");
            String downloadsStr = formatDownloads(downloads);

            csvData.append(csv(date)).append(",")
                    .append(completed).append(",")
                    .append(incomplete).append(",")
                    .append(csv(uploadsStr)).append(",")
                    .append(csv(downloadsStr)).append(",")
                    .append(points).append("\n");
        }

        try {
            Uri contentUri = writeCsvToDownloads(csvData.toString());
            Toast.makeText(this, R.string.csv_exported, Toast.LENGTH_SHORT).show();
            
            Intent intent = ShareCompat.IntentBuilder.from(this)
                    .setType("text/csv")
                    .setStream(contentUri)
                    .setChooserTitle("Export History")
                    .createChooserIntent()
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            
            startActivity(intent);

        } catch (IOException e) {
            Toast.makeText(this, "Export failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private Uri writeCsvToDownloads(String csvData) throws IOException {
        String fileName = "SmartStudyHistory.csv";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
            values.put(MediaStore.Downloads.MIME_TYPE, "text/csv");
            values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
            Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri == null) throw new IOException("Could not create Downloads file");
            try (OutputStream stream = getContentResolver().openOutputStream(uri)) {
                if (stream == null) throw new IOException("Could not open Downloads file");
                stream.write(csvData.getBytes(StandardCharsets.UTF_8));
            }
            return uri;
        }

        File folder = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        if (!folder.exists() && !folder.mkdirs()) {
            throw new IOException("Could not open Downloads folder");
        }
        File file = new File(folder, fileName);
        try (FileOutputStream stream = new FileOutputStream(file)) {
            stream.write(csvData.getBytes(StandardCharsets.UTF_8));
        }
        return FileProvider.getUriForFile(this, getPackageName() + ".provider", file);
    }

    private long getLong(Map<String, Object> dayData, String key) {
        if (dayData == null) return 0;
        Object value = dayData.get(key);
        return value instanceof Number ? ((Number) value).longValue() : 0;
    }

    private double getDouble(Map<String, Object> dayData, String key) {
        if (dayData == null) return 0.0;
        Object value = dayData.get(key);
        return value instanceof Number ? ((Number) value).doubleValue() : 0.0;
    }

    private String formatDownloads(Map<String, Object> downloads) {
        if (downloads == null || downloads.isEmpty()) return "";
        StringJoiner joiner = new StringJoiner(" | ");
        for (Map.Entry<String, Object> entry : downloads.entrySet()) {
            joiner.add(entry.getKey() + ": " + entry.getValue());
        }
        return joiner.toString();
    }

    private String csv(String value) {
        if (value == null) return "";
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private void applyDepthAnimation(View view) {
        view.setCameraDistance(12000f);
        view.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    v.animate().scaleX(0.95f).scaleY(0.95f).rotationY(-5f).translationZ(10f).setDuration(120).start();
                    break;
                case android.view.MotionEvent.ACTION_UP:
                case android.view.MotionEvent.ACTION_CANCEL:
                    v.animate().scaleX(1f).scaleY(1f).rotationY(0f).translationZ(0f).setDuration(180).start();
                    break;
                default:
                    break;
            }
            return false;
        });
    }
}
