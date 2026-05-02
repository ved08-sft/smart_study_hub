package com.example.smart_study_hub;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.Map;

public class DashboardViewModel extends ViewModel {
    private final MutableLiveData<Map<String, Object>> userData = new MutableLiveData<>();
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final FirebaseAuth mAuth = FirebaseAuth.getInstance();

    public LiveData<Map<String, Object>> getUserData() {
        return userData;
    }

    public void fetchUserData() {
        String uid = mAuth.getUid();
        if (uid != null) {
            db.collection("users").document(uid).addSnapshotListener((value, error) -> {
                if (value != null && value.exists()) {
                    userData.setValue(value.getData());
                }
            });
        }
    }
}
