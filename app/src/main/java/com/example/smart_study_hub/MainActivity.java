package com.example.smart_study_hub;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.FirebaseFirestore;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class MainActivity extends AppCompatActivity {

    Button selectFileBtn, uploadBtn;
    Uri fileUri;

    FirebaseFirestore db;

    // 🔥 IMPORTANT: replace with your Cloudinary cloud name
    String cloudName = "dxsubd9o2";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        selectFileBtn = findViewById(R.id.selectFileBtn);
        uploadBtn = findViewById(R.id.uploadBtn);

        db = FirebaseFirestore.getInstance();

        selectFileBtn.setOnClickListener(v -> {
            Intent intent = new Intent();
            intent.setType("*/*");
            intent.setAction(Intent.ACTION_GET_CONTENT);
            startActivityForResult(intent, 1);
        });

        uploadBtn.setOnClickListener(v -> {
            if (fileUri != null) {
                uploadToCloudinary(fileUri);
            } else {
                Toast.makeText(this, "Select file first", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void uploadToCloudinary(Uri fileUri) {
        try {
            InputStream inputStream = getContentResolver().openInputStream(fileUri);

            OkHttpClient client = new OkHttpClient();

            RequestBody fileBody = RequestBody.create(
                    inputStream.readAllBytes(),
                    MediaType.parse("application/octet-stream")
            );

            RequestBody requestBody = new MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart("file", "myfile", fileBody)
                    .addFormDataPart("upload_preset", "unsigned_upload")
                    .build();

            Request request = new Request.Builder()
                    .url("https://api.cloudinary.com/v1_1/" + cloudName + "/auto/upload")
                    .post(requestBody)
                    .build();

            client.newCall(request).enqueue(new Callback() {

                @Override
                public void onFailure(Call call, IOException e) {
                    runOnUiThread(() ->
                            Toast.makeText(MainActivity.this, "Upload Failed", Toast.LENGTH_SHORT).show());
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {

                    if (response.isSuccessful()) {

                        String responseData = response.body().string();

                        runOnUiThread(() ->
                                Toast.makeText(MainActivity.this, "Upload Successful", Toast.LENGTH_SHORT).show());

                        saveToFirestore(responseData);

                    } else {
                        runOnUiThread(() ->
                                Toast.makeText(MainActivity.this, "Upload Error", Toast.LENGTH_SHORT).show());
                    }
                }
            });

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error reading file", Toast.LENGTH_SHORT).show();
        }
    }

    private void saveToFirestore(String data) {
        Map<String, Object> map = new HashMap<>();
        map.put("fileData", data);
        map.put("timestamp", System.currentTimeMillis());

        db.collection("files")
                .add(map)
                .addOnSuccessListener(unused ->
                        Toast.makeText(this, "Saved to Firestore", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Firestore Error", Toast.LENGTH_SHORT).show());
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == 1 && resultCode == RESULT_OK && data != null) {
            fileUri = data.getData();
            Toast.makeText(this, "File Selected", Toast.LENGTH_SHORT).show();
        }
    }
}
