package com.example.smart_study_hub;

import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.smart_study_hub.databinding.ActivityAccessNotesBinding;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public class AccessNotesActivity extends AppCompatActivity implements NoteAdapter.OnNoteClickListener {

    private ActivityAccessNotesBinding binding;
    private FirebaseFirestore db;
    private String uid;
    private Map<Integer, Map<String, List<String>>> subjectMap;
    private List<Note> noteList;
    private NoteAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAccessNotesBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db = FirebaseFirestore.getInstance();
        uid = FirebaseAuth.getInstance().getUid();
        subjectMap = SubjectData.getSubjectMap();

        noteList = new ArrayList<>();
        adapter = new NoteAdapter(noteList, this);
        binding.notesRv.setLayoutManager(new LinearLayoutManager(this));
        binding.notesRv.setAdapter(adapter);
        binding.notesRv.setLayoutAnimation(AnimationUtils.loadLayoutAnimation(this, R.anim.layout_slide_fade));

        setupSpinners();
        loadPointsBalance();
    }

    private void loadPointsBalance() {
        db.collection("users").document(uid).get().addOnSuccessListener(documentSnapshot -> {
            Double points = documentSnapshot.getDouble("points");
            binding.pointsBalanceTv.setText(getString(R.string.points_balance_format, points != null ? points : 0.0));
        });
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
                setupBranchSpinner((int) parent.getItemAtPosition(position));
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
                setupSubjectSpinner(sem, (String) parent.getItemAtPosition(position));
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

        binding.subjectSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                fetchNotes(sem, branch, (String) parent.getItemAtPosition(position));
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void fetchNotes(int sem, String branch, String subject) {
        binding.progressBar.setVisibility(View.VISIBLE);
        binding.emptyStateLayout.setVisibility(View.GONE);
        binding.statusTv.setText(R.string.loading_notes);
        noteList.clear();
        adapter.notifyDataSetChanged();
        db.collection("notes")
                .whereEqualTo("semester", sem)
                .whereEqualTo("branch", branch)
                .whereEqualTo("subject", subject)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    noteList.clear();
                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        Note note = doc.toObject(Note.class);
                        if (note != null) {
                            note.setId(doc.getId());
                            noteList.add(note);
                        }
                    }
                    noteList.sort(Comparator.comparingLong(Note::getUploadTimestamp).reversed());
                    adapter.notifyDataSetChanged();
                    binding.notesRv.scheduleLayoutAnimation();
                    binding.progressBar.setVisibility(View.GONE);
                    binding.emptyStateLayout.setVisibility(noteList.isEmpty() ? View.VISIBLE : View.GONE);
                    binding.statusTv.setText(noteList.isEmpty()
                            ? getString(R.string.no_notes)
                            : getString(R.string.notes_found_format, noteList.size(), subject));
                })
                .addOnFailureListener(e -> {
                    binding.progressBar.setVisibility(View.GONE);
                    binding.emptyStateLayout.setVisibility(View.VISIBLE);
                    binding.statusTv.setText(R.string.notes_load_failed);
                    Snackbar.make(binding.getRoot(), "Access Notes error: " + e.getMessage(), Snackbar.LENGTH_LONG).show();
                });
    }

    @Override
    public void onViewClick(Note note) {
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setData(Uri.parse(note.getFileUrl()));
        startActivity(intent);
    }

    @Override
    public void onDownloadClick(Note note) {
        db.collection("users").document(uid).get().addOnSuccessListener(documentSnapshot -> {
            Double value = documentSnapshot.getDouble("points");
            double points = value != null ? value : 0.0;
            binding.pointsBalanceTv.setText(getString(R.string.points_balance_format, points));
            if (points < 1.5) {
                new MaterialAlertDialogBuilder(this)
                        .setTitle("Insufficient Points")
                        .setMessage(R.string.insufficient_points)
                        .setPositiveButton("OK", null)
                        .show();
            } else {
                new MaterialAlertDialogBuilder(this)
                        .setTitle("Download Note")
                        .setMessage(R.string.download_note_confirm)
                        .setPositiveButton("Download", (dialog, which) -> executeDownload(note))
                        .setNegativeButton(R.string.cancel, null)
                        .show();
            }
        });
    }

    private void executeDownload(Note note) {
        DownloadManager downloadManager = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
        DownloadManager.Request request = new DownloadManager.Request(Uri.parse(note.getFileUrl()));
        request.setTitle(note.getTitle());
        request.setDescription("Downloading study note...");
        request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
        request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, note.getTitle() + ".pdf");
        downloadManager.enqueue(request);

        db.collection("users").document(uid).update(
                "points", FieldValue.increment(-1.5),
                "notesDownloaded", FieldValue.increment(1)
        ).addOnSuccessListener(unused -> {
            HistoryManager.getInstance().updatePointsSnapshot(uid);
            loadPointsBalance();
        });

        PointsManager.getInstance().addPointsForUser(note.getUploaderId(), 2.0);

        if (note.getId() != null) {
            db.collection("notes").document(note.getId()).update("downloadCount", FieldValue.increment(1));
        }
        HistoryManager.getInstance().logDownload(note.getUploaderId(), note.getTitle());

        Snackbar.make(binding.getRoot(), "Download started! -1.5 points", Snackbar.LENGTH_SHORT).show();
    }
}
