package com.example.smart_study_hub;

import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class HistoryManager {
    private static HistoryManager instance;
    private final FirebaseFirestore db;

    private HistoryManager() {
        db = FirebaseFirestore.getInstance();
    }

    public static synchronized HistoryManager getInstance() {
        if (instance == null) {
            instance = new HistoryManager();
        }
        return instance;
    }

    private String getToday() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
    }

    public void logUpload(String uid, String title) {
        Map<String, Object> data = new HashMap<>();
        data.put("uploads", FieldValue.arrayUnion(title));
        db.collection("history").document(uid).collection("days").document(getToday())
                .set(data, SetOptions.merge());
        updatePointsSnapshot(uid);
    }

    public void logDownload(String uid, String noteTitle) {
        String path = "uploadsDownloaded." + noteTitle.replace(".", "_");
        db.collection("history").document(uid).collection("days").document(getToday())
                .update(path, FieldValue.increment(1))
                .addOnFailureListener(e -> {
                    Map<String, Object> data = new HashMap<>();
                    Map<String, Object> downloads = new HashMap<>();
                    downloads.put(noteTitle.replace(".", "_"), 1);
                    data.put("uploadsDownloaded", downloads);
                    db.collection("history").document(uid).collection("days").document(getToday()).set(data, SetOptions.merge());
                });
        updatePointsSnapshot(uid);
    }

    public void updateTaskStats(String uid, int completed, int incomplete) {
        db.collection("history").document(uid).collection("days").document(getToday())
                .update("tasksCompleted", FieldValue.increment(completed),
                        "tasksNotCompleted", FieldValue.increment(incomplete))
                .addOnFailureListener(e -> {
                    Map<String, Object> data = new HashMap<>();
                    data.put("tasksCompleted", completed);
                    data.put("tasksNotCompleted", incomplete);
                    db.collection("history").document(uid).collection("days").document(getToday()).set(data, SetOptions.merge());
                });
        updatePointsSnapshot(uid);
    }

    public void updatePointsSnapshot(String uid) {
        db.collection("users").document(uid).get().addOnSuccessListener(userDoc -> {
            Double points = userDoc.getDouble("points");
            if (points == null) return;
            Map<String, Object> data = new HashMap<>();
            data.put("totalPointsBalance", points);
            db.collection("history").document(uid).collection("days").document(getToday())
                    .set(data, SetOptions.merge());
        });
    }
}
