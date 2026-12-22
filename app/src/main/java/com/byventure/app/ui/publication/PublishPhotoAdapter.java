package com.byventure.app.ui.publication;

import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.byventure.app.R;

import java.util.List;

/**
 * Горизонтальная галерея окна публикации: локальные превью выбранных фото
 * и плитка добавления. Сами локальные URI не отправляются как URL на сервер.
 */
public final class PublishPhotoAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_PHOTO = 0;
    private static final int TYPE_ADD = 1;

    public interface Listener {
        void onAddPhoto();

        void onRemovePhoto(int position);
    }

    private final List<Uri> photos;
    private final Listener listener;

    public PublishPhotoAdapter(List<Uri> photos, Listener listener) {
        this.photos = photos;
        this.listener = listener;
    }

    public int getPhotoCount() {
        return photos.size();
    }

    /** Добавляет выбранные локальные фото в галерею (только для превью, без загрузки на сервер). */
    public void addPhotos(List<Uri> uris) {
        if (uris == null || uris.isEmpty()) {
            return;
        }
        int before = photos.size();
        for (Uri uri : uris) {
            if (uri != null) {
                photos.add(uri);
            }
        }
        if (photos.size() > before) {
            notifyDataSetChanged();
        }
    }

    /** Удаляет фото из локальной галереи по позиции. */
    public void removePhoto(int position) {
        if (position < 0 || position >= photos.size()) {
            return;
        }
        photos.remove(position);
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return position == photos.size() ? TYPE_ADD : TYPE_PHOTO;
    }

    @Override
    public int getItemCount() {
        return photos.size() + 1;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_ADD) {
            View view = inflater.inflate(R.layout.item_publish_photo_add, parent, false);
            return new AddViewHolder(view);
        }
        View view = inflater.inflate(R.layout.item_publish_photo, parent, false);
        return new PhotoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof AddViewHolder) {
            holder.itemView.setOnClickListener(v -> listener.onAddPhoto());
            return;
        }

        PhotoViewHolder photoHolder = (PhotoViewHolder) holder;
        Uri uri = photos.get(position);
        photoHolder.photo.setImageDrawable(null);
        photoHolder.photo.setImageURI(uri);
        photoHolder.remove.setOnClickListener(v -> {
            int adapterPosition = photoHolder.getBindingAdapterPosition();
            if (adapterPosition != RecyclerView.NO_POSITION) {
                listener.onRemovePhoto(adapterPosition);
            }
        });
    }

    static final class PhotoViewHolder extends RecyclerView.ViewHolder {
        final ImageView photo;
        final ImageButton remove;

        PhotoViewHolder(@NonNull View itemView) {
            super(itemView);
            photo = itemView.findViewById(R.id.ivPublishPhoto);
            remove = itemView.findViewById(R.id.btnRemovePublishPhoto);
        }
    }

    static final class AddViewHolder extends RecyclerView.ViewHolder {
        AddViewHolder(@NonNull View itemView) {
            super(itemView);
        }
    }
}
