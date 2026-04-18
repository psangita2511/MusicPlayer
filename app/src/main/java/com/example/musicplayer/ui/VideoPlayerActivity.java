package com.example.musicplayer.ui;

import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageButton;
import android.widget.MediaController;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.musicplayer.R;

public class VideoPlayerActivity extends AppCompatActivity {

    private VideoView videoView;
    private ImageButton btnBack, btnPlayPause;
    private TextView tvTitle, tvCurrentTime, tvTotalTime;
    private SeekBar seekBar;
    private View controlsLayout;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable hideControlsRunnable;
    private Runnable progressRunnable;
    private boolean controlsVisible = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.activity_video_player);

        String videoPath = getIntent().getStringExtra("video_path");
        String videoTitle = getIntent().getStringExtra("video_title");

        initViews();

        if (videoTitle != null) tvTitle.setText(videoTitle);

        if (videoPath != null) {
            playVideo(videoPath);
        } else {
            Toast.makeText(this, "Cannot play video", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void initViews() {
        videoView = findViewById(R.id.video_view);
        btnBack = findViewById(R.id.btn_back);
        btnPlayPause = findViewById(R.id.btn_play_pause);
        tvTitle = findViewById(R.id.tv_title);
        tvCurrentTime = findViewById(R.id.tv_current_time);
        tvTotalTime = findViewById(R.id.tv_total_time);
        seekBar = findViewById(R.id.seek_bar);
        controlsLayout = findViewById(R.id.controls_layout);

        btnBack.setOnClickListener(v -> onBackPressed());

        btnPlayPause.setOnClickListener(v -> {
            if (videoView.isPlaying()) {
                videoView.pause();
                btnPlayPause.setImageResource(R.drawable.ic_play);
            } else {
                videoView.start();
                btnPlayPause.setImageResource(R.drawable.ic_pause);
            }
            resetHideTimer();
        });

        videoView.setOnClickListener(v -> toggleControls());

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (fromUser) {
                    videoView.seekTo(progress);
                    tvCurrentTime.setText(formatTime(progress));
                }
            }
            @Override public void onStartTrackingTouch(SeekBar sb) { stopHideTimer(); }
            @Override public void onStopTrackingTouch(SeekBar sb) { resetHideTimer(); }
        });
    }

    private void playVideo(String path) {
        videoView.setVideoURI(Uri.parse(path));
        videoView.setOnPreparedListener(mp -> {
            mp.setOnVideoSizeChangedListener((mp1, w, h) -> {});
            videoView.start();
            btnPlayPause.setImageResource(R.drawable.ic_pause);
            int duration = videoView.getDuration();
            seekBar.setMax(duration);
            tvTotalTime.setText(formatTime(duration));
            startProgressUpdate();
            resetHideTimer();
        });

        videoView.setOnCompletionListener(mp -> {
            btnPlayPause.setImageResource(R.drawable.ic_play);
            showControls();
        });

        videoView.setOnErrorListener((mp, what, extra) -> {
            Toast.makeText(this, "Cannot play this video", Toast.LENGTH_SHORT).show();
            finish();
            return true;
        });
    }

    private void startProgressUpdate() {
        progressRunnable = new Runnable() {
            @Override
            public void run() {
                if (videoView.isPlaying()) {
                    int current = videoView.getCurrentPosition();
                    seekBar.setProgress(current);
                    tvCurrentTime.setText(formatTime(current));
                }
                handler.postDelayed(this, 500);
            }
        };
        handler.post(progressRunnable);
    }

    private void toggleControls() {
        if (controlsVisible) {
            hideControls();
        } else {
            showControls();
            resetHideTimer();
        }
    }

    private void showControls() {
        controlsVisible = true;
        controlsLayout.animate().alpha(1f).setDuration(200).start();
        controlsLayout.setVisibility(View.VISIBLE);
    }

    private void hideControls() {
        controlsVisible = false;
        controlsLayout.animate().alpha(0f).setDuration(200).withEndAction(() ->
                controlsLayout.setVisibility(View.INVISIBLE)).start();
    }

    private void resetHideTimer() {
        stopHideTimer();
        hideControlsRunnable = () -> {
            if (videoView.isPlaying()) hideControls();
        };
        handler.postDelayed(hideControlsRunnable, 3000);
    }

    private void stopHideTimer() {
        if (hideControlsRunnable != null) {
            handler.removeCallbacks(hideControlsRunnable);
        }
    }

    private String formatTime(int ms) {
        long minutes = (ms / 1000) / 60;
        long seconds = (ms / 1000) % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (videoView.isPlaying()) videoView.pause();
    }

    @Override
    protected void onDestroy() {
        stopHideTimer();
        if (progressRunnable != null) handler.removeCallbacks(progressRunnable);
        super.onDestroy();
    }
}
