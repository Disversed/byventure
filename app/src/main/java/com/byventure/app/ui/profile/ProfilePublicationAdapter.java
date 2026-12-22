package com.byventure.app.ui.profile;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.byventure.app.R;
import com.byventure.app.data.remote.dto.response.PublicationResponse;
import com.byventure.app.ui.common.RemoteImageLoader;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Карточки собственных публикаций во вкладке «Публикации» профиля. */
public final class ProfilePublicationAdapter
        extends RecyclerView.Adapter<ProfilePublicationAdapter.PublicationViewHolder> {

    public interface OnPublicationClickListener {
        void onPublicationClick(PublicationResponse publication);
    }

    public interface OnPublicationDeleteListener {
        void onPublicationDelete(PublicationResponse publication);
    }

    private final List<PublicationResponse> items = new ArrayList<>();
    private final Set<Long> deletingIds = new HashSet<>();
    private final OnPublicationClickListener clickListener;
    private final OnPublicationDeleteListener deleteListener;

    public ProfilePublicationAdapter(OnPublicationClickListener clickListener,
                                     OnPublicationDeleteListener deleteListener) {
        this.clickListener = clickListener;
        this.deleteListener = deleteListener;
    }

    /** Заменяет список собственных публикаций в адаптере. */
    public void setItems(@Nullable List<PublicationResponse> publications) {
        items.clear();
        if (publications != null) {
            items.addAll(publications);
        }
        notifyDataSetChanged();
    }

    /** Включает/выключает блокировку кнопки удаления, пока идёт запрос к серверу. */
    public void setDeleting(long publicationId, boolean deleting) {
        if (deleting) {
            deletingIds.add(publicationId);
        } else {
            deletingIds.remove(publicationId);
        }
        for (int i = 0; i < items.size(); i++) {
            PublicationResponse publication = items.get(i);
            if (publication != null && publication.getId() != null
                    && publication.getId() == publicationId) {
                notifyItemChanged(i);
                break;
            }
        }
    }

    @NonNull
    @Override
    public PublicationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_profile_publication, parent, false);
        return new PublicationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PublicationViewHolder holder, int position) {
        PublicationResponse publication = items.get(position);

        String title = publication.getTitle();
        if (title == null || title.trim().isEmpty()) {
            title = holder.itemView.getContext().getString(R.string.profile_untitled);
        } else {
            title = title.trim();
        }
        holder.title.setText(title);

        String description = publication.getDescription();
        if (description != null && !description.trim().isEmpty()) {
            holder.description.setText(description);
            holder.description.setVisibility(View.VISIBLE);
        } else {
            holder.description.setText("");
            holder.description.setVisibility(View.GONE);
        }

        RemoteImageLoader.bind(holder.image, resolvePhotoUrl(publication));

        Long publicationId = publication.getId();
        boolean deleting = publicationId != null && deletingIds.contains(publicationId);
        holder.delete.setEnabled(publicationId != null && publicationId > 0 && !deleting);
        holder.delete.setAlpha(deleting ? 0.4f : 1f);

        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null && publication.getTravelId() != null
                    && publication.getTravelId() > 0) {
                clickListener.onPublicationClick(publication);
            }
        });

        holder.delete.setOnClickListener(v -> {
            if (deleteListener == null || publicationId == null || publicationId <= 0) {
                return;
            }
            if (deletingIds.contains(publicationId)) {
                return;
            }
            deleteListener.onPublicationDelete(publication);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    /** Возвращает URL обложки или первого фото публикации, если он задан. */
    @Nullable
    private String resolvePhotoUrl(PublicationResponse publication) {
        if (publication.getCoverPhotoUrl() != null
                && !publication.getCoverPhotoUrl().trim().isEmpty()) {
            return publication.getCoverPhotoUrl().trim();
        }
        if (publication.getPhotos() != null) {
            for (String photo : publication.getPhotos()) {
                if (photo != null && !photo.trim().isEmpty()) {
                    return photo.trim();
                }
            }
        }
        return null;
    }

    static final class PublicationViewHolder extends RecyclerView.ViewHolder {
        final ImageView image;
        final TextView title;
        final TextView description;
        final ImageButton delete;

        PublicationViewHolder(@NonNull View itemView) {
            super(itemView);
            image = itemView.findViewById(R.id.viewPublicationImage);
            title = itemView.findViewById(R.id.tvPublicationTitle);
            description = itemView.findViewById(R.id.tvPublicationDescription);
            delete = itemView.findViewById(R.id.btnDeletePublication);
        }
    }
}
