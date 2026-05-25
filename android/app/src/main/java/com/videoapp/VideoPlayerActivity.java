package com.videoapp;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.OptIn;
import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.MediaItem;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.datasource.okhttp.OkHttpDataSource;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.videoapp.adapters.CommentAdapter;
import com.videoapp.api.ApiClient;
import com.videoapp.api.ApiService;
import com.videoapp.api.models.Comment;
import com.videoapp.api.models.CommentRequest;
import com.videoapp.api.models.VideoProgress;
import com.videoapp.databinding.ActivityVideoPlayerBinding;
import com.videoapp.utils.SessionManager;

import java.util.ArrayList;
import java.util.List;

import okhttp3.OkHttpClient;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class VideoPlayerActivity extends AppCompatActivity {

    private static final int PROGRESS_UPDATE_INTERVAL_MS = 5000;
    private static final String BASE_URL = "http://10.0.2.2:8080/";

    private ActivityVideoPlayerBinding binding;
    private SessionManager sessionManager;
    private ApiService apiService;
    private ExoPlayer player;
    private CommentAdapter commentAdapter;
    private long videoId;
    private long totalDurationSeconds = 0;
    private boolean isCompleted = false;

    private final Handler progressHandler = new Handler(Looper.getMainLooper());
    private final Runnable progressRunnable = new Runnable() {
        @Override
        public void run() {
            saveProgress();
            progressHandler.postDelayed(this, PROGRESS_UPDATE_INTERVAL_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityVideoPlayerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);
        apiService = ApiClient.getService(this);

        videoId = getIntent().getLongExtra("videoId", -1);
        String videoTitle = getIntent().getStringExtra("videoTitle");

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(videoTitle != null ? videoTitle : getString(R.string.video_player));
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        commentAdapter = new CommentAdapter(new ArrayList<>());
        binding.recyclerViewComments.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerViewComments.setAdapter(commentAdapter);

        binding.btnSendComment.setOnClickListener(v -> sendComment());

        initPlayer();
        loadProgress();
        loadComments();
    }

    @OptIn(markerClass = UnstableApi.class)
    private void initPlayer() {
        OkHttpClient okHttpClient = ApiClient.getOkHttpClient(this);
        OkHttpDataSource.Factory dataSourceFactory = new OkHttpDataSource.Factory(okHttpClient);
        DefaultMediaSourceFactory mediaSourceFactory = new DefaultMediaSourceFactory(this)
                .setDataSourceFactory(dataSourceFactory);

        player = new ExoPlayer.Builder(this)
                .setMediaSourceFactory(mediaSourceFactory)
                .build();

        binding.playerView.setPlayer(player);

        String streamUrl = BASE_URL + "api/videos/" + videoId + "/stream";
        MediaItem mediaItem = MediaItem.fromUri(streamUrl);
        player.setMediaItem(mediaItem);
        player.prepare();

        player.addListener(new androidx.media3.common.Player.Listener() {
            @Override
            public void onPlaybackStateChanged(int playbackState) {
                if (playbackState == androidx.media3.common.Player.STATE_READY) {
                    long durationMs = player.getDuration();
                    if (durationMs > 0) {
                        totalDurationSeconds = durationMs / 1000;
                        binding.progressWatchBar.setMax((int) totalDurationSeconds);
                    }
                }
            }
        });
    }

    private void loadProgress() {
        apiService.getProgress(videoId).enqueue(new Callback<VideoProgress>() {
            @Override
            public void onResponse(Call<VideoProgress> call, Response<VideoProgress> response) {
                if (response.isSuccessful() && response.body() != null) {
                    VideoProgress progress = response.body();
                    isCompleted = progress.completed;
                    if (progress.watchedSeconds > 0 && player != null) {
                        player.seekTo(progress.watchedSeconds * 1000);
                    }
                    updateCompletedBadge();
                    binding.progressWatchBar.setProgress((int) progress.watchedSeconds);
                }
                player.play();
                startProgressUpdates();
            }

            @Override
            public void onFailure(Call<VideoProgress> call, Throwable t) {
                player.play();
                startProgressUpdates();
            }
        });
    }

    private void loadComments() {
        apiService.getComments(videoId).enqueue(new Callback<List<Comment>>() {
            @Override
            public void onResponse(Call<List<Comment>> call, Response<List<Comment>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    commentAdapter.updateComments(response.body());
                }
            }

            @Override
            public void onFailure(Call<List<Comment>> call, Throwable t) {
                // Silently fail for comments
            }
        });
    }

    private void sendComment() {
        String content = binding.etComment.getText() != null
                ? binding.etComment.getText().toString().trim() : "";
        if (content.isEmpty()) return;

        binding.etComment.setEnabled(false);
        CommentRequest request = new CommentRequest(content);

        apiService.addComment(videoId, request).enqueue(new Callback<Comment>() {
            @Override
            public void onResponse(Call<Comment> call, Response<Comment> response) {
                binding.etComment.setEnabled(true);
                if (response.isSuccessful() && response.body() != null) {
                    binding.etComment.setText("");
                    loadComments();
                } else {
                    Toast.makeText(VideoPlayerActivity.this,
                            R.string.error_sending_comment, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Comment> call, Throwable t) {
                binding.etComment.setEnabled(true);
                Toast.makeText(VideoPlayerActivity.this,
                        R.string.error_network, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveProgress() {
        if (player == null) return;
        long currentPositionMs = player.getCurrentPosition();
        long watchedSeconds = currentPositionMs / 1000;

        boolean completed = false;
        if (totalDurationSeconds > 0) {
            double percentage = (double) watchedSeconds / totalDurationSeconds;
            completed = percentage >= 0.9;
        }

        binding.progressWatchBar.setProgress((int) watchedSeconds);

        if (completed && !isCompleted) {
            isCompleted = true;
            updateCompletedBadge();
        }

        VideoProgress progress = new VideoProgress();
        progress.watchedSeconds = watchedSeconds;
        progress.completed = isCompleted;

        apiService.updateProgress(videoId, progress).enqueue(new Callback<VideoProgress>() {
            @Override
            public void onResponse(Call<VideoProgress> call, Response<VideoProgress> response) {
                // Progress saved silently
            }

            @Override
            public void onFailure(Call<VideoProgress> call, Throwable t) {
                // Silently fail
            }
        });
    }

    private void updateCompletedBadge() {
        binding.tvCompleted.setVisibility(isCompleted ? View.VISIBLE : View.GONE);
    }

    private void startProgressUpdates() {
        progressHandler.postDelayed(progressRunnable, PROGRESS_UPDATE_INTERVAL_MS);
    }

    private void stopProgressUpdates() {
        progressHandler.removeCallbacks(progressRunnable);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (player != null) {
            player.pause();
        }
        stopProgressUpdates();
        saveProgress();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (player != null) {
            player.play();
        }
        startProgressUpdates();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopProgressUpdates();
        if (player != null) {
            player.release();
            player = null;
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
