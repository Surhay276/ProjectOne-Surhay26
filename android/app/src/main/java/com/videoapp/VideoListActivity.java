package com.videoapp;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.videoapp.adapters.VideoAdapter;
import com.videoapp.api.ApiClient;
import com.videoapp.api.ApiService;
import com.videoapp.api.models.Video;
import com.videoapp.databinding.ActivityVideoListBinding;
import com.videoapp.utils.SessionManager;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class VideoListActivity extends AppCompatActivity implements VideoAdapter.OnVideoClickListener {

    private ActivityVideoListBinding binding;
    private SessionManager sessionManager;
    private VideoAdapter videoAdapter;
    private ApiService apiService;
    private long courseId;
    private String courseTitle;

    private String pendingVideoTitle;
    private String pendingVideoDescription;

    private final ActivityResultLauncher<Intent> videoPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri videoUri = result.getData().getData();
                    if (videoUri != null) {
                        uploadVideo(videoUri);
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityVideoListBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);
        apiService = ApiClient.getService(this);

        courseId = getIntent().getLongExtra("courseId", -1);
        courseTitle = getIntent().getStringExtra("courseTitle");

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(courseTitle != null ? courseTitle : getString(R.string.videos_title));
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        videoAdapter = new VideoAdapter(new ArrayList<>(), this);
        binding.recyclerView.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerView.setAdapter(videoAdapter);

        if (sessionManager.isAdmin()) {
            binding.fabUploadVideo.setVisibility(View.VISIBLE);
            binding.fabUploadVideo.setOnClickListener(v -> showUploadVideoDialog());
        } else {
            binding.fabUploadVideo.setVisibility(View.GONE);
        }

        loadVideos();
    }

    private void loadVideos() {
        binding.progressBar.setVisibility(View.VISIBLE);
        apiService.getVideosForCourse(courseId).enqueue(new Callback<List<Video>>() {
            @Override
            public void onResponse(Call<List<Video>> call, Response<List<Video>> response) {
                binding.progressBar.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null) {
                    videoAdapter.updateVideos(response.body());
                    binding.tvEmpty.setVisibility(response.body().isEmpty() ? View.VISIBLE : View.GONE);
                } else if (response.code() == 401) {
                    handleUnauthorized();
                } else {
                    showError(getString(R.string.error_loading_videos));
                }
            }

            @Override
            public void onFailure(Call<List<Video>> call, Throwable t) {
                binding.progressBar.setVisibility(View.GONE);
                showError(getString(R.string.error_network));
            }
        });
    }

    private void showUploadVideoDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_upload_video, null);
        TextInputEditText etTitle = dialogView.findViewById(R.id.et_video_title);
        TextInputEditText etDescription = dialogView.findViewById(R.id.et_video_description);

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.upload_video)
                .setView(dialogView)
                .setPositiveButton(R.string.select_video, (dialog, which) -> {
                    pendingVideoTitle = etTitle.getText() != null ? etTitle.getText().toString().trim() : "";
                    pendingVideoDescription = etDescription.getText() != null ? etDescription.getText().toString().trim() : "";
                    if (pendingVideoTitle.isEmpty()) {
                        Toast.makeText(this, R.string.error_title_required, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    openVideoPicker();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void openVideoPicker() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("video/*");
        videoPickerLauncher.launch(intent);
    }

    private void uploadVideo(Uri videoUri) {
        binding.progressBar.setVisibility(View.VISIBLE);
        Toast.makeText(this, R.string.uploading_video, Toast.LENGTH_SHORT).show();

        new Thread(() -> {
            try {
                InputStream inputStream = getContentResolver().openInputStream(videoUri);
                if (inputStream == null) {
                    runOnUiThread(() -> {
                        binding.progressBar.setVisibility(View.GONE);
                        showError("Could not open video file");
                    });
                    return;
                }

                File tempFile = File.createTempFile("upload_", ".mp4", getCacheDir());
                FileOutputStream fos = new FileOutputStream(tempFile);
                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    fos.write(buffer, 0, bytesRead);
                }
                fos.close();
                inputStream.close();

                RequestBody requestFile = RequestBody.create(tempFile, MediaType.parse("video/*"));
                MultipartBody.Part filePart = MultipartBody.Part.createFormData("file", tempFile.getName(), requestFile);
                RequestBody titleBody = RequestBody.create(pendingVideoTitle, MediaType.parse("text/plain"));
                RequestBody descriptionBody = RequestBody.create(
                        pendingVideoDescription != null ? pendingVideoDescription : "",
                        MediaType.parse("text/plain"));
                RequestBody courseIdBody = RequestBody.create(String.valueOf(courseId), MediaType.parse("text/plain"));

                apiService.uploadVideo(filePart, titleBody, descriptionBody, courseIdBody)
                        .enqueue(new Callback<Video>() {
                            @Override
                            public void onResponse(Call<Video> call, Response<Video> response) {
                                tempFile.delete();
                                runOnUiThread(() -> {
                                    binding.progressBar.setVisibility(View.GONE);
                                    if (response.isSuccessful()) {
                                        loadVideos();
                                        Toast.makeText(VideoListActivity.this,
                                                R.string.video_uploaded_success, Toast.LENGTH_SHORT).show();
                                    } else {
                                        showError(getString(R.string.error_uploading_video));
                                    }
                                });
                            }

                            @Override
                            public void onFailure(Call<Video> call, Throwable t) {
                                tempFile.delete();
                                runOnUiThread(() -> {
                                    binding.progressBar.setVisibility(View.GONE);
                                    showError(getString(R.string.error_network));
                                });
                            }
                        });

            } catch (IOException e) {
                runOnUiThread(() -> {
                    binding.progressBar.setVisibility(View.GONE);
                    showError("Error processing video: " + e.getMessage());
                });
            }
        }).start();
    }

    @Override
    public void onVideoClick(Video video) {
        Intent intent = new Intent(this, VideoPlayerActivity.class);
        intent.putExtra("videoId", video.id);
        intent.putExtra("videoTitle", video.title);
        startActivity(intent);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void handleUnauthorized() {
        sessionManager.clearSession();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
