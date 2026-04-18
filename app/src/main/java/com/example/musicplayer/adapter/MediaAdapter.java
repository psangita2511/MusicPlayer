package com.example.musicplayer.adapter;

import android.content.Context;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.example.musicplayer.R;
import com.example.musicplayer.model.MediaItem;

import java.util.ArrayList;
import java.util.List;

public class MediaAdapter extends RecyclerView.Adapter<MediaAdapter.MediaViewHolder> {

    private List<MediaItem> mediaItems = new ArrayList<>();
    private List<MediaItem> filteredItems = new ArrayList<>();
    private final Context context;
    private OnItemClickListener listener;
    private int currentPlayingIndex = -1;

    public interface OnItemClickListener {
        void onItemClick(MediaItem item, int position);
        void onMoreClick(MediaItem item, int position);
    }

    public MediaAdapter(Context context) {
        this.context = context;
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public void setMediaItems(List<MediaItem> items) {
        this.mediaItems = new ArrayList<>(items);
        this.filteredItems = new ArrayList<>(items);
        notifyDataSetChanged();
    }

    public void filter(String query) {
        filteredItems.clear();
        if (query == null || query.isEmpty()) {
            filteredItems.addAll(mediaItems);
        } else {
            String lowerQuery = query.toLowerCase();
            for (MediaItem item : mediaItems) {
                if (item.getTitle().toLowerCase().contains(lowerQuery) ||
                        item.getArtist().toLowerCase().contains(lowerQuery)) {
                    filteredItems.add(item);
                }
            }
        }
        notifyDataSetChanged();
    }

    public void setCurrentPlayingIndex(int index) {
        int old = currentPlayingIndex;
        currentPlayingIndex = index;
        if (old >= 0 && old < filteredItems.size()) notifyItemChanged(old);
        if (index >= 0 && index < filteredItems.size()) notifyItemChanged(index);
    }

    public List<MediaItem> getFilteredItems() {
        return filteredItems;
    }

    @NonNull
    @Override
    public MediaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_media, parent, false);
        return new MediaViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MediaViewHolder holder, int position) {
        MediaItem item = filteredItems.get(position);
        holder.bind(item, position == currentPlayingIndex);
    }

    @Override
    public int getItemCount() {
        return filteredItems.size();
    }

    class MediaViewHolder extends RecyclerView.ViewHolder {
        ImageView ivThumbnail, ivPlaying;
        TextView tvTitle, tvArtist, tvDuration;
        View viewNowPlaying;

        MediaViewHolder(@NonNull View itemView) {
            super(itemView);
            ivThumbnail = itemView.findViewById(R.id.iv_thumbnail);
            ivPlaying = itemView.findViewById(R.id.iv_playing);
            tvTitle = itemView.findViewById(R.id.tv_title);
            tvArtist = itemView.findViewById(R.id.tv_artist);
            tvDuration = itemView.findViewById(R.id.tv_duration);
            viewNowPlaying = itemView.findViewById(R.id.view_now_playing);
        }

        void bind(MediaItem item, boolean isPlaying) {
            tvTitle.setText(item.getTitle());
            tvArtist.setText(item.getArtist().isEmpty() ? "Unknown Artist" : item.getArtist());
            tvDuration.setText(item.getFormattedDuration());

            if (item.getAlbumArtUri() != null && !item.getAlbumArtUri().isEmpty()) {
                Glide.with(context)
                        .load(Uri.parse(item.getAlbumArtUri()))
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .placeholder(item.isVideo() ? R.drawable.ic_video_placeholder : R.drawable.ic_music_placeholder)
                        .error(item.isVideo() ? R.drawable.ic_video_placeholder : R.drawable.ic_music_placeholder)
                        .centerCrop()
                        .into(ivThumbnail);
            } else {
                ivThumbnail.setImageResource(item.isVideo() ?
                        R.drawable.ic_video_placeholder : R.drawable.ic_music_placeholder);
            }

            viewNowPlaying.setVisibility(isPlaying ? View.VISIBLE : View.GONE);
            ivPlaying.setVisibility(isPlaying ? View.VISIBLE : View.GONE);

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onItemClick(item, getAdapterPosition());
                }
            });

            itemView.setOnLongClickListener(v -> {
                if (listener != null) {
                    listener.onMoreClick(item, getAdapterPosition());
                }
                return true;
            });
        }
    }
}
