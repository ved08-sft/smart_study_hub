package com.example.smart_study_hub;

import android.animation.ValueAnimator;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.BitmapDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.lifecycle.ViewModelProvider;
import com.example.smart_study_hub.databinding.ActivityDashboardBinding;
import com.example.smart_study_hub.databinding.FragmentDashboardBinding;
import com.example.smart_study_hub.databinding.NavHeaderBinding;
import com.example.smart_study_hub.databinding.ItemNavStatBinding;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import java.util.Map;

public class DashboardActivity extends AppCompatActivity {

    private ActivityDashboardBinding binding;
    private DashboardViewModel viewModel;
    private NavHeaderBinding headerBinding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDashboardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(DashboardViewModel.class);

        setSupportActionBar(binding.toolbar);
        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, binding.drawerLayout, binding.toolbar, R.string.yes, R.string.no);
        binding.drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        View headerView = binding.navigationView.getHeaderView(0);
        headerBinding = NavHeaderBinding.bind(headerView);

        setupDashboardFragment();
        observeViewModel();
        setupClickListeners();

        viewModel.fetchUserData();
    }

    private void setupDashboardFragment() {
        FragmentDashboardBinding dashBinding = FragmentDashboardBinding.inflate(getLayoutInflater());
        binding.container.addView(dashBinding.getRoot());
        applyDepthAnimation(dashBinding.shareNotesCard);
        applyDepthAnimation(dashBinding.accessNotesCard);
        applyDepthAnimation(dashBinding.plannerCard);
        applyDepthAnimation(dashBinding.openPlannerBtn);

        dashBinding.shareNotesCard.setOnClickListener(v -> startActivity(new Intent(this, ShareNotesActivity.class)));
        dashBinding.accessNotesCard.setOnClickListener(v -> startActivity(new Intent(this, AccessNotesActivity.class)));
        dashBinding.openPlannerBtn.setOnClickListener(v -> startActivity(new Intent(this, PlannerActivity.class)));

        viewModel.getUserData().observe(this, data -> {
            if (data != null) {
                String name = (String) data.get("name");
                dashBinding.greetingTv.setText(getString(R.string.hello_name, name));
            }
        });
    }

    private void observeViewModel() {
        viewModel.getUserData().observe(this, data -> {
            if (data != null) {
                updateHeader(data);
            }
        });
    }

    private void updateHeader(Map<String, Object> data) {
        String name = (String) data.get("name");
        String email = (String) data.get("email");
        headerBinding.userNameTv.setText(name);
        headerBinding.userEmailTv.setText(email);
        headerBinding.userAvatarIv.setImageDrawable(new BitmapDrawable(getResources(), createAvatar(name)));

        double points = getDouble(data, "points");
        long notesUploaded = getLong(data, "notesUploaded");
        long notesDownloaded = getLong(data, "notesDownloaded");
        long tasksCompleted = getLong(data, "tasksCompleted");
        String lastLogin = (String) data.get("lastLoginDate");

        headerBinding.profileSummaryTv.setText(String.format("Balance %.1f pts | Uploads %d | Downloads %d", points, notesUploaded, notesDownloaded));
        headerBinding.downloadCapacityTv.setText(getString(R.string.download_capacity_format, (int) Math.floor(points / 1.5)));
        headerBinding.lastLoginTv.setText(getString(R.string.last_login_format, lastLogin == null || lastLogin.isEmpty() ? "Today pending" : lastLogin));

        updateStat(headerBinding.statNotesUploaded, R.raw.upload_lottie, "Notes Uploaded", notesUploaded);
        updateStat(headerBinding.statPointsBalance, R.raw.points_lottie, "Points Balance", points);
        updateStat(headerBinding.statNotesDownloaded, R.raw.download_lottie, "Notes Downloaded", notesDownloaded);
        updateStat(headerBinding.statTasksCompleted, R.raw.task_lottie, "Tasks Completed", tasksCompleted);
    }

    private void updateStat(ItemNavStatBinding statBinding, int lottieRes, String label, Number value) {
        statBinding.statIcon.setAnimation(lottieRes);
        statBinding.statLabel.setText(label);
        animateCount(statBinding.statValue, value);
    }

    private void animateCount(TextView textView, Number targetValue) {
        ValueAnimator animator = ValueAnimator.ofFloat(0, targetValue.floatValue());
        animator.setDuration(800);
        animator.addUpdateListener(animation -> {
            float val = (float) animation.getAnimatedValue();
            if (targetValue instanceof Integer || (val % 1 == 0)) {
                textView.setText(String.valueOf((int) val));
            } else {
                textView.setText(String.format("%.1f", val));
            }
        });
        animator.start();
    }

    private Bitmap createAvatar(String name) {
        int size = 200;
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint();
        paint.setColor(Color.parseColor("#E50914"));
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint);

        paint.setColor(Color.WHITE);
        paint.setTextSize(80);
        paint.setTextAlign(Paint.Align.CENTER);
        
        String initials = "";
        String[] parts = name.split(" ");
        if (parts.length > 0) initials += parts[0].substring(0, 1).toUpperCase();
        if (parts.length > 1) initials += parts[parts.length - 1].substring(0, 1).toUpperCase();

        float xPos = canvas.getWidth() / 2f;
        float yPos = (canvas.getHeight() / 2f) - ((paint.descent() + paint.ascent()) / 2f);
        canvas.drawText(initials, xPos, yPos, paint);
        return bitmap;
    }

    private void setupClickListeners() {
        headerBinding.logoutBtn.setOnClickListener(v -> showLogoutDialog());
        headerBinding.viewHistoryBtn.setOnClickListener(v -> startActivity(new Intent(this, HistoryActivity.class)));
    }

    private long getLong(Map<String, Object> data, String key) {
        Object value = data.get(key);
        return value instanceof Number ? ((Number) value).longValue() : 0L;
    }

    private double getDouble(Map<String, Object> data, String key) {
        Object value = data.get(key);
        return value instanceof Number ? ((Number) value).doubleValue() : 0.0;
    }

    private void applyDepthAnimation(View view) {
        view.setCameraDistance(12000f);
        view.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    v.animate().scaleX(0.97f).scaleY(0.97f).rotationY(4f).translationZ(14f).setDuration(120).start();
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

    private void showLogoutDialog() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.logout)
                .setMessage(R.string.logout_confirm)
                .setPositiveButton(R.string.yes, (dialog, which) -> {
                    FirebaseAuth.getInstance().signOut();
                    startActivity(new Intent(this, HomeActivity.class));
                    finishAffinity();
                })
                .setNegativeButton(R.string.no, null)
                .show();
    }

    @Override
    public void onBackPressed() {
        if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
            binding.drawerLayout.closeDrawer(GravityCompat.START);
        } else {
            super.onBackPressed();
        }
    }
}
