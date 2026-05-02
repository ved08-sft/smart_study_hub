package com.example.smart_study_hub;

import android.content.Context;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import java.util.HashMap;
import java.util.Map;

public class PointsManager {
    private static final double INITIAL_POINTS = 30.0;
    private static final int MILESTONE_STEP = 50;
    private static final double MILESTONE_BONUS = 20.0;
    private static PointsManager instance;
    private final FirebaseFirestore db;

    private PointsManager() {
        db = FirebaseFirestore.getInstance();
    }

    public static synchronized PointsManager getInstance() {
        if (instance == null) {
            instance = new PointsManager();
        }
        return instance;
    }

    public void checkMilestone(Context context, String uid) {
        db.collection("users").document(uid).get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists()) {
                Double points = documentSnapshot.getDouble("points");
                if (points != null && points > 0 && points % MILESTONE_STEP == 0) {
                    awardBonus(context, uid);
                } else {
                    HistoryManager.getInstance().updatePointsSnapshot(uid);
                }
            }
        });
    }

    public void checkMilestone(Context context, String uid, double oldPoints) {
        db.collection("users").document(uid).get().addOnSuccessListener(documentSnapshot -> {
            Double newPoints = documentSnapshot.getDouble("points");
            if (newPoints == null) return;
            if ((int) (newPoints / MILESTONE_STEP) > (int) (oldPoints / MILESTONE_STEP)) {
                awardBonus(context, uid);
            } else {
                HistoryManager.getInstance().updatePointsSnapshot(uid);
            }
        });
    }

    public void addPoints(Context context, String uid, double amount) {
        db.collection("users").document(uid).get().addOnSuccessListener(snapshot -> {
            Double oldPointsValue = snapshot.getDouble("points");
            double oldPoints = oldPointsValue != null ? oldPointsValue : INITIAL_POINTS;
            Map<String, Object> updates = oldPointsValue != null
                    ? pointUpdate(amount)
                    : baseUserDocument(uid, oldPoints + amount);
            db.collection("users").document(uid).set(updates, SetOptions.merge())
                    .addOnSuccessListener(unused -> checkMilestone(context, uid, oldPoints));
        });
    }

    public void addPointsForUser(String uid, double amount) {
        db.collection("users").document(uid).get().addOnSuccessListener(snapshot -> {
            Double oldPointsValue = snapshot.getDouble("points");
            double oldPoints = oldPointsValue != null ? oldPointsValue : 0.0;
            db.collection("users").document(uid).set(pointUpdate(amount), SetOptions.merge())
                    .addOnSuccessListener(unused -> checkMilestoneWithoutDialog(uid, oldPoints));
        });
    }

    private void checkMilestoneWithoutDialog(String uid, double oldPoints) {
        db.collection("users").document(uid).get().addOnSuccessListener(documentSnapshot -> {
            Double newPoints = documentSnapshot.getDouble("points");
            if (newPoints == null) return;
            if ((int) (newPoints / MILESTONE_STEP) > (int) (oldPoints / MILESTONE_STEP)) {
                db.collection("users").document(uid).set(pointUpdate(MILESTONE_BONUS), SetOptions.merge())
                        .addOnSuccessListener(unused -> HistoryManager.getInstance().updatePointsSnapshot(uid));
            } else {
                HistoryManager.getInstance().updatePointsSnapshot(uid);
            }
        });
    }

    private void awardBonus(Context context, String uid) {
        db.collection("users").document(uid).update("points", FieldValue.increment(MILESTONE_BONUS))
                .addOnSuccessListener(aVoid -> {
                    HistoryManager.getInstance().updatePointsSnapshot(uid);
                    new MaterialAlertDialogBuilder(context)
                            .setTitle("Bonus!")
                            .setMessage(context.getString(R.string.bonus_points))
                            .setPositiveButton(R.string.great, null)
                            .show();
                });
    }

    public void addPoints(String uid, double amount) {
        addPointsForUser(uid, amount);
    }

    public void deductPoints(String uid, double amount) {
        db.collection("users").document(uid).set(pointUpdate(-amount), SetOptions.merge())
                .addOnSuccessListener(unused -> HistoryManager.getInstance().updatePointsSnapshot(uid));
    }

    private Map<String, Object> pointUpdate(double amount) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("points", FieldValue.increment(amount));
        return updates;
    }

    private Map<String, Object> baseUserDocument(String uid, double points) {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        String email = currentUser != null && currentUser.getEmail() != null ? currentUser.getEmail() : "";
        String name = email.contains("@") ? email.substring(0, email.indexOf("@")) : "Student";
        Map<String, Object> user = new HashMap<>();
        user.put("name", name);
        user.put("email", email);
        user.put("points", points);
        user.put("notesUploaded", 0);
        user.put("notesDownloaded", 0);
        user.put("tasksCompleted", 0);
        user.put("lastLoginDate", "");
        return user;
    }
}
