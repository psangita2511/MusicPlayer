package com.example.musicplayer.ui;

import android.Manifest;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.musicplayer.R;
import com.example.musicplayer.adapter.MediaAdapter;
import com.example.musicplayer.model.MediaItem;
import com.example.musicplayer.model.MediaLoader;
import com.example.musicplayer.service.MediaPlayerService;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity implements MediaPlayerService.OnMediaPlayerListener {

    private static final int PERMISSION_REQUEST = 100;

    private RecyclerView recyclerView;
    private MediaAdapter adapter;
    private ProgressBar progressBar;
    private TextView tvEmpty, tvTabAudio, tvTabVideo;
    private LinearLayout miniPlayer;
    private TextView tvMiniTitle, tvMiniArtist;
    private ImageView ivMiniArt, ivMiniPlayPause;
    private EditText etSearch;
    private View tabIndicatorAudio, tabIndicatorVideo;

    private MediaPlayerService playerService;
    private boolean serviceBound = false;
    private List<MediaItem> audioList = new ArrayList<>();
    private List<MediaItem> videoList = new ArrayList<>();
    private boolean showingAudio = true;

    private final ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            MediaPlayerService.LocalBinder binder = (MediaPlayerService.LocalBinder) service;
            playerService = binder.getService();
            playerService.setListener(MainActivity.this);
            serviceBound = true;
            updateMiniPlayer();
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            serviceBound = false;
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        initViews();
        checkPermissions();
    }

    private void initViews() {
        recyclerView = findViewById(R.id.recycler_view);
        progressBar = findViewById(R.id.progress_bar);
        tvEmpty = findViewById(R.id.tv_empty);
        tvTabAudio = findViewById(R.id.tv_tab_audio);
        tvTabVideo = findViewById(R.id.tv_tab_video);
        miniPlayer = findViewById(R.id.mini_player);
        tvMiniTitle = findViewById(R.id.tv_mini_title);
        tvMiniArtist = findViewById(R.id.tv_mini_artist);
        ivMiniArt = findViewById(R.id.iv_mini_art);
        ivMiniPlayPause = findViewById(R.id.iv_mini_play_pause);
        etSearch = findViewById(R.id.et_search);
        tabIndicatorAudio = findViewById(R.id.tab_indicator_audio);
        tabIndicatorVideo = findViewById(R.id.tab_indicator_video);

        adapter = new MediaAdapter(this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        adapter.setOnItemClickListener(new MediaAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(MediaItem item, int position) {
                List<MediaItem> currentList = adapter.getFilteredItems();
                if (item.isVideo()) {
                    Intent intent = new Intent(MainActivity.this, VideoPlayerActivity.class);
                    intent.putExtra("video_path", item.getPath());
                    intent.putExtra("video_title", item.getTitle());
                    startActivity(intent);
                } else {
                    startAudioPlayback(currentList, position);
                    openPlayerActivity();
                }
            }

            @Override
            public void onMoreClick(MediaItem item, int position) {
                Toast.makeText(MainActivity.this,
                        item.getTitle() + "\n" + item.getFormattedDuration(),
                        Toast.LENGTH_SHORT).show();
            }
        });

        tvTabAudio.setOnClickListener(v -> switchTab(true));
        tvTabVideo.setOnClickListener(v -> switchTab(false));

        miniPlayer.setOnClickListener(v -> openPlayerActivity());

        ivMiniPlayPause.setOnClickListener(v -> {
            if (serviceBound && playerService != null) {
                if (playerService.isPlaying()) {
                    playerService.pause();
                } else {
                    playerService.resume();
                }
            }
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) {
                adapter.filter(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void switchTab(boolean audio) {
        showingAudio = audio;
        tabIndicatorAudio.setVisibility(audio ? View.VISIBLE : View.INVISIBLE);
        tabIndicatorVideo.setVisibility(audio ? View.INVISIBLE : View.VISIBLE);
        tvTabAudio.setAlpha(audio ? 1.0f : 0.5f);
        tvTabVideo.setAlpha(audio ? 0.5f : 1.0f);
        adapter.setMediaItems(audio ? audioList : videoList);
        etSearch.setText("");
        tvEmpty.setVisibility(adapter.getItemCount() == 0 ? View.VISIBLE : View.GONE);
        tvEmpty.setText(audio ? "No audio files found" : "No video files found");
    }

    private void startAudioPlayback(List<MediaItem> items, int index) {
        Intent serviceIntent = new Intent(this, MediaPlayerService.class);
        ContextCompat.startForegroundService(this, serviceIntent);

        if (!serviceBound) {
            Intent bindIntent = new Intent(this, MediaPlayerService.class);
            bindService(bindIntent, serviceConnection, Context.BIND_AUTO_CREATE);
        }

        if (serviceBound && playerService != null) {
            playerService.setPlaylist(items, index);
            adapter.setCurrentPlayingIndex(index);
        } else {
            // Service not yet bound, start and bind
            Intent bindIntent = new Intent(this, MediaPlayerService.class);
            bindService(bindIntent, new ServiceConnection() {
                @Override
                public void onServiceConnected(ComponentName name, IBinder binder) {
                    MediaPlayerService.LocalBinder lb = (MediaPlayerService.LocalBinder) binder;
                    playerService = lb.getService();
                    playerService.setListener(MainActivity.this);
                    serviceBound = true;
                    playerService.setPlaylist(items, index);
                    adapter.setCurrentPlayingIndex(index);
                }
                @Override
                public void onServiceDisconnected(ComponentName name) {
                    serviceBound = false;
                }
            }, Context.BIND_AUTO_CREATE);
        }
    }

    private void openPlayerActivity() {
        Intent intent = new Intent(this, PlayerActivity.class);
        startActivity(intent);
    }

    private void checkPermissions() {
        List<String> permissions = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_AUDIO)
                    != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.READ_MEDIA_AUDIO);
            }
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VIDEO)
                    != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.READ_MEDIA_VIDEO);
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE);
            }
        }

        if (permissions.isEmpty()) {
            loadMedia();
        } else {
            ActivityCompat.requestPermissions(this,
                    permissions.toArray(new String[0]), PERMISSION_REQUEST);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST) {
            boolean allGranted = true;
            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }
            if (allGranted) {
                loadMedia();
            } else {
                Toast.makeText(this, "Permission required to access media files", Toast.LENGTH_LONG).show();
                tvEmpty.setVisibility(View.VISIBLE);
                tvEmpty.setText("Permission denied. Cannot access media files.");
                progressBar.setVisibility(View.GONE);
            }
        }
    }

    private void loadMedia() {
        progressBar.setVisibility(View.VISIBLE);
        new AsyncTask<Void, Void, Void>() {
            @Override
            protected Void doInBackground(Void... voids) {
                audioList = MediaLoader.loadAudio(MainActivity.this);
                videoList = MediaLoader.loadVideo(MainActivity.this);
                return null;
            }

            @Override
            protected void onPostExecute(Void unused) {
                progressBar.setVisibility(View.GONE);
                adapter.setMediaItems(audioList);
                tvEmpty.setVisibility(audioList.isEmpty() ? View.VISIBLE : View.GONE);
                tvEmpty.setText("No audio files found");
            }
        }.execute();
    }

    private void updateMiniPlayer() {
        if (serviceBound && playerService != null && playerService.getCurrentItem() != null) {
            MediaItem item = playerService.getCurrentItem();
            miniPlayer.setVisibility(View.VISIBLE);
            tvMiniTitle.setText(item.getTitle());
            tvMiniArtist.setText(item.getArtist().isEmpty() ? "Unknown" : item.getArtist());
            ivMiniPlayPause.setImageResource(playerService.isPlaying() ?
                    R.drawable.ic_pause : R.drawable.ic_play);
            if (item.getAlbumArtUri() != null) {
                Glide.with(this)
                        .load(Uri.parse(item.getAlbumArtUri()))
                        .placeholder(R.drawable.ic_music_placeholder)
                        .error(R.drawable.ic_music_placeholder)
                        .centerCrop()
                        .into(ivMiniArt);
            }
        } else {
            miniPlayer.setVisibility(View.GONE);
        }
    }

    @Override
    public void onPlaybackStateChanged(boolean playing) {
        runOnUiThread(() -> {
            ivMiniPlayPause.setImageResource(playing ? R.drawable.ic_pause : R.drawable.ic_play);
            miniPlayer.setVisibility(View.VISIBLE);
        });
    }

    @Override
    public void onTrackChanged(MediaItem item) {
        runOnUiThread(() -> {
            tvMiniTitle.setText(item.getTitle());
            tvMiniArtist.setText(item.getArtist().isEmpty() ? "Unknown" : item.getArtist());
            if (item.getAlbumArtUri() != null) {
                Glide.with(this)
                        .load(Uri.parse(item.getAlbumArtUri()))
                        .placeholder(R.drawable.ic_music_placeholder)
                        .into(ivMiniArt);
            }
            miniPlayer.setVisibility(View.VISIBLE);
        });
    }

    @Override
    public void onProgressChanged(int progress, int duration) {}

    @Override
    public void onError(String message) {
        runOnUiThread(() -> Toast.makeText(this, message, Toast.LENGTH_SHORT).show());
    }

    @Override
    protected void onStart() {
        super.onStart();
        Intent intent = new Intent(this, MediaPlayerService.class);
        bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE);
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (serviceBound) {
            playerService.setListener(null);
            unbindService(serviceConnection);
            serviceBound = false;
        }
    }
}
