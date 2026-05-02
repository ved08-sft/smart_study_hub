package com.example.smart_study_hub;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import com.example.smart_study_hub.databinding.ActivityShareNotesBinding;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ShareNotesActivity extends AppCompatActivity {

    private ActivityShareNotesBinding binding;
    private FirebaseFirestore db;
    private String uid;
    private Uri selectedFileUri;
    private String selectedMimeType;
    private Map<Integer, Map<String, List<String>>> subjectMap;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityShareNotesBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db = FirebaseFirestore.getInstance();
        uid = FirebaseAuth.getInstance().getUid();
        subjectMap = SubjectData.getSubjectMap();

        setupSpinners();
        applyDepthAnimation(binding.chooseFileBtn);
        applyDepthAnimation(binding.uploadBtn);
        
        binding.chooseFileBtn.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.setType("*/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(intent, 100);
        });

        binding.uploadBtn.setOnClickListener(v -> validateAndUpload());
    }

    private void setupSpinners() {
        List<Integer> sems = new ArrayList<>(subjectMap.keySet());
        Collections.sort(sems);
        ArrayAdapter<Integer> semAdapter = new ArrayAdapter<>(this, R.layout.item_spinner_selected, sems);
        semAdapter.setDropDownViewResource(R.layout.item_spinner_dropdown);
        binding.semesterSpinner.setAdapter(semAdapter);

        binding.semesterSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                int sem = (int) parent.getItemAtPosition(position);
                setupBranchSpinner(sem);
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void setupBranchSpinner(int sem) {
        List<String> branches = new ArrayList<>(subjectMap.get(sem).keySet());
        ArrayAdapter<String> branchAdapter = new ArrayAdapter<>(this, R.layout.item_spinner_selected, branches);
        branchAdapter.setDropDownViewResource(R.layout.item_spinner_dropdown);
        binding.branchSpinner.setAdapter(branchAdapter);

        binding.branchSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String branch = (String) parent.getItemAtPosition(position);
                setupSubjectSpinner(sem, branch);
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void setupSubjectSpinner(int sem, String branch) {
        List<String> subjects = subjectMap.get(sem).get(branch);
        ArrayAdapter<String> subjectAdapter = new ArrayAdapter<>(this, R.layout.item_spinner_selected, subjects);
        subjectAdapter.setDropDownViewResource(R.layout.item_spinner_dropdown);
        binding.subjectSpinner.setAdapter(subjectAdapter);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 100 && resultCode == RESULT_OK && data != null) {
            selectedFileUri = data.getData();
            selectedMimeType = getContentResolver().getType(selectedFileUri);
            final int flags = data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            try {
                getContentResolver().takePersistableUriPermission(selectedFileUri, flags);
            } catch (SecurityException ignored) {
            }
            binding.fileNameTv.setText(getDisplayName(selectedFileUri));
            binding.fileNameTv.setVisibility(View.VISIBLE);
        }
    }

    private String getDisplayName(Uri uri) {
        try (Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (nameIndex >= 0) {
                    return cursor.getString(nameIndex);
                }
            }
        }
        return uri.getLastPathSegment();
    }

    private void validateAndUpload() {
        String title = binding.noteTitleEt.getText().toString().trim();
        if (uid == null) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Login Required")
                    .setMessage("Please login again before uploading notes.")
                    .setPositiveButton(R.string.login, (dialog, which) -> {
                        startActivity(new Intent(this, LoginActivity.class));
                        finish();
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .show();
            return;
        }
        if (title.isEmpty() || selectedFileUri == null) {
            Snackbar.make(binding.getRoot(), "Title and File are required", Snackbar.LENGTH_SHORT).show();
            return;
        }

        String subject = binding.subjectSpinner.getSelectedItem().toString();
        new MaterialAlertDialogBuilder(this)
                .setTitle("Upload Note")
                .setMessage(getString(R.string.upload_note_confirm, subject))
                .setPositiveButton(R.string.upload, (dialog, which) -> startUpload())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void startUpload() {
        binding.progressBar.setVisibility(View.VISIBLE);
        binding.uploadBtn.setEnabled(false);

        MediaManager.get().upload(selectedFileUri)
                .unsigned(CloudinaryConfig.UPLOAD_PRESET)
                .option("resource_type", "auto")
                .callback(new UploadCallback() {
                    @Override
                    public void onStart(String requestId) {}
                    @Override
                    public void onProgress(String requestId, long bytes, long totalBytes) {}
                    @Override
                    public void onSuccess(String requestId, Map resultData) {
                        saveNoteToFirestore((String) resultData.get("secure_url"));
                    }
                    @Override
                    public void onError(String requestId, ErrorInfo error) {
                        runOnUiThread(() -> {
                            binding.progressBar.setVisibility(View.GONE);
                            binding.uploadBtn.setEnabled(true);
                            Snackbar.make(binding.getRoot(), "Upload failed: " + error.getDescription(), Snackbar.LENGTH_LONG).show();
                        });
                    }
                    @Override
                    public void onReschedule(String requestId, ErrorInfo error) {}
                }).dispatch();
    }

    private void saveNoteToFirestore(String fileUrl) {
        String title = binding.noteTitleEt.getText().toString().trim();
        String desc = binding.noteDescEt.getText().toString().trim();
        int sem = (int) binding.semesterSpinner.getSelectedItem();
        String branch = binding.branchSpinner.getSelectedItem().toString();
        String subject = binding.subjectSpinner.getSelectedItem().toString();

        db.collection("users").document(uid).get().addOnSuccessListener(userDoc -> {
            FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
            String fallbackEmail = currentUser != null && currentUser.getEmail() != null ? currentUser.getEmail() : "";
            String uploaderName = userDoc.getString("name");
            if (uploaderName == null || uploaderName.trim().isEmpty()) {
                uploaderName = fallbackEmail.contains("@") ? fallbackEmail.substring(0, fallbackEmail.indexOf("@")) : "Student";
            }

            Map<String, Object> note = new HashMap<>();
            note.put("uploaderId", uid);
            note.put("uploaderName", uploaderName);
            note.put("semester", sem);
            note.put("branch", branch);
            note.put("subject", subject);
            note.put("title", title);
            note.put("description", desc);
            note.put("fileUrl", fileUrl);
            note.put("fileType", selectedMimeType != null ? selectedMimeType : "application/octet-stream");
            note.put("uploadTimestamp", FieldValue.serverTimestamp());
            note.put("downloadCount", 0);

            db.collection("notes").add(note).addOnSuccessListener(documentReference -> {
                updateUserPointsAndHistory(title, userDoc.getDouble("points") != null ? userDoc.getDouble("points") : 0.0);
            }).addOnFailureListener(e -> showUploadError(e.getMessage()));
        }).addOnFailureListener(e -> showUploadError(e.getMessage()));
    }

    private void updateUserPointsAndHistory(String title, double oldPoints) {
        Map<String, Object> userUpdates = new HashMap<>();
        userUpdates.put("notesUploaded", FieldValue.increment(1));
        db.collection("users").document(uid).set(userUpdates, SetOptions.merge()).addOnSuccessListener(aVoid -> {
            PointsManager.getInstance().addPoints(this, uid, 5.0);
            HistoryManager.getInstance().logUpload(uid, title);
            Snackbar.make(binding.getRoot(), "Note uploaded! +5 points earned", Snackbar.LENGTH_LONG).show();
            resetUI();
        }).addOnFailureListener(e -> showUploadError(e.getMessage()));
    }

    private void resetUI() {
        binding.progressBar.setVisibility(View.GONE);
        binding.uploadBtn.setEnabled(true);
        binding.noteTitleEt.setText("");
        binding.noteDescEt.setText("");
        binding.fileNameTv.setVisibility(View.GONE);
        selectedFileUri = null;
        selectedMimeType = null;
    }

    private void showUploadError(String message) {
        binding.progressBar.setVisibility(View.GONE);
        binding.uploadBtn.setEnabled(true);
        String displayMessage = message;
        if (message != null && message.contains("PERMISSION_DENIED")) {
            displayMessage = "Firestore rejected this upload. Publish the project's firestore.rules in Firebase Console or run firebase deploy --only firestore:rules.";
        }
        Snackbar.make(binding.getRoot(), "Upload failed: " + displayMessage, Snackbar.LENGTH_LONG).show();
    }

    private void applyDepthAnimation(View view) {
        view.setCameraDistance(12000f);
        view.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    v.animate().scaleX(0.96f).scaleY(0.96f).rotationX(6f).translationZ(12f).setDuration(120).start();
                    break;
                case android.view.MotionEvent.ACTION_UP:
                case android.view.MotionEvent.ACTION_CANCEL:
                    v.animate().scaleX(1f).scaleY(1f).rotationX(0f).translationZ(0f).setDuration(180).start();
                    break;
                default:
                    break;
            }
            return false;
        });
    }
}
