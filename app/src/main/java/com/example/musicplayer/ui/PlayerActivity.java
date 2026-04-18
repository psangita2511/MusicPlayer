package com.example.musicplayer.ui;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.musicplayer.R;
import com.example.musicplayer.model.MediaItem;
import com.example.musicplayer.service.MediaPlayerService;

public class PlayerActivity extends AppCompatActivity implements MediaPlayerService.OnMediaPlayerListener {

    private ImageView ivAlbumArt;
    private TextView tvTitle, tvArtist, tvCurrentTime, tvTotalTime;
    private SeekBar seekBar;
    private ImageButton btnPlayPause, btnNext, btnPrev, btnStop, btnBack;

    private MediaPlayerService playerService;
    private boolean serviceBound = false;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable progressRunnable;

    private final ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            MediaPlayerService.LocalBinder binder = (MediaPlayerService.LocalBinder) service;
            playerService = binder.getService();
            playerService.setListener(PlayerActivity.this);
            serviceBound = true;
            updateUI();
            startProgressUpdate();
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            serviceBound = false;
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_player);
        initViews();
        bindToService();
    }

    private void initViews() {
        ivAlbumArt = findViewById(R.id.iv_album_art);
        tvTitle = findViewById(R.id.tv_title);
        tvArtist = findViewById(R.id.tv_artist);
        tvCurrentTime = findViewById(R.id.tv_current_time);
        tvTotalTime = findViewById(R.id.tv_total_time);
        seekBar = findViewById(R.id.seek_bar);
        btnPlayPause = findViewById(R.id.btn_play_pause);
        btnNext = findViewById(R.id.btn_next);
        btnPrev = findViewById(R.id.btn_prev);
        btnStop = findViewById(R.id.btn_stop);
        btnBack = findViewById(R.id.btn_back);

        btnBack.setOnClickListener(v -> onBackPressed());

        btnPlayPause.setOnClickListener(v -> {
            if (serviceBound && playerService != null) {
                if (playerService.isPlaying()) {
                    playerService.pause();
                } else {
                    playerService.resume();
                }
            }
        });

        btnNext.setOnClickListener(v -> {
            if (serviceBound && playerService != null) playerService.playNext();
        });

        btnPrev.setOnClickListener(v -> {
            if (serviceBound && playerService != null) playerService.playPrevious();
        });

        btnStop.setOnClickListener(v -> {
            if (serviceBound && playerService != null) {
                playerService.stop();
                finish();
            }
        });

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser && serviceBound && playerService != null) {
                    playerService.seekTo(progress);
                    tvCurrentTime.setText(formatTime(progress));
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    private void bindToService() {
        Intent intent = new Intent(this, MediaPlayerService.class);
        bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE);
    }

    private void updateUI() {
        if (serviceBound && playerService != null) {
            MediaItem item = playerService.getCurrentItem();
            if (item != null) {
                tvTitle.setText(item.getTitle());
                tvArtist.setText(item.getArtist().isEmpty() ? "Unknown Artist" : item.getArtist());

                if (item.getAlbumArtUri() != null && !item.getAlbumArtUri().isEmpty()) {
                    Glide.with(this)
                            .load(Uri.parse(item.getAlbumArtUri()))
                            .placeholder(R.drawable.ic_music_note_large)
                            .error(R.drawable.ic_music_note_large)
                            .centerCrop()
                            .into(ivAlbumArt);
                } else {
                    ivAlbumArt.setImageResource(R.drawable.ic_music_note_large);
                }

                int duration = playerService.getDuration();
                seekBar.setMax(duration);
                tvTotalTime.setText(formatTime(duration));
            }

            btnPlayPause.setImageResource(playerService.isPlaying() ?
                    R.drawable.ic_pause : R.drawable.ic_play);
        }
    }

    private void startProgressUpdate() {
        progressRunnable = new Runnable() {
            @Override
            public void run() {
                if (serviceBound && playerService != null) {
                    int current = playerService.getCurrentPosition();
                    seekBar.setProgress(current);
                    tvCurrentTime.setText(formatTime(current));
                }
                handler.postDelayed(this, 500);
            }
        };
        handler.post(progressRunnable);
    }

    private void stopProgressUpdate() {
        if (progressRunnable != null) {
            handler.removeCallbacks(progressRunnable);
        }
    }

    private String formatTime(int ms) {
        long minutes = (ms / 1000) / 60;
        long seconds = (ms / 1000) % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }

    @Override
    public void onPlaybackStateChanged(boolean playing) {
        runOnUiThread(() -> btnPlayPause.setImageResource(
                playing ? R.drawable.ic_pause : R.drawable.ic_play));
    }

    @Override
    public void onTrackChanged(MediaItem item) {
        runOnUiThread(() -> {
            tvTitle.setText(item.getTitle());
            tvArtist.setText(item.getArtist().isEmpty() ? "Unknown Artist" : item.getArtist());
            if (item.getAlbumArtUri() != null) {
                Glide.with(this)
                        .load(Uri.parse(item.getAlbumArtUri()))
                        .placeholder(R.drawable.ic_music_note_large)
                        .into(ivAlbumArt);
            } else {
                ivAlbumArt.setImageResource(R.drawable.ic_music_note_large);
            }
            if (serviceBound && playerService != null) {
                int duration = playerService.getDuration();
                seekBar.setMax(duration);
                tvTotalTime.setText(formatTime(duration));
            }
        });
    }

    @Override
    public void onProgressChanged(int progress, int duration) {
        runOnUiThread(() -> {
            seekBar.setMax(duration);
            seekBar.setProgress(progress);
            tvCurrentTime.setText(formatTime(progress));
            tvTotalTime.setText(formatTime(duration));
        });
    }

    @Override
    public void onError(String message) {
        runOnUiThread(() -> Toast.makeText(this, message, Toast.LENGTH_SHORT).show());
    }

    @Override
    protected void onDestroy() {
        stopProgressUpdate();
        if (serviceBound) {
            playerService.setListener(null);
            unbindService(serviceConnection);
            serviceBound = false;
        }
        super.onDestroy();
    }
}
