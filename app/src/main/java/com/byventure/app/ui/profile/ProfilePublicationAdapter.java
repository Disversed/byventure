package com.byventure.app.ui.profile;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.byventure.app.R;
import com.byventure.app.data.remote.dto.response.PublicationResponse;
import com.byventure.app.ui.common.RemoteImageLoader;

import java.util.ArrayList;
import java.util.List;

public final class ProfilePublicationAdapter
        extends RecyclerView.Adapter<ProfilePublicationAdapter.PublicationViewHolder> {

    public interface OnPublicationClickListener {
        void onPublicationClick(PublicationResponse publication);
    }

    public interface OnPublicationDeleteListener {
        void onPublicationDelete(PublicationResponse publication);
    }

    private final List<PublicationResponse> items = new ArrayList<>();
    private final OnPublicationClickListener clickListener;
    private final OnPublicationDeleteListener deleteListener;

    public ProfilePublicationAdapter(OnPublicationClickListener clickListener,
                                     OnPublicationDeleteListener deleteListener) {
        this.clickListener = clickListener;
        this.deleteListener = deleteListener;
    }

    public void setItems(List<PublicationResponse> publications) {
        items.clear();
        items.addAll(publications);
        notifyDataSetChanged();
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

        holder.title.setText(publication.getTitle());
        holder.description.setText(publication.getDescription());
        holder.description.setVisibility(
                publication.getDescription() == null || publication.getDescription().isEmpty()
                        ? View.GONE
                        : View.VISIBLE
        );
        RemoteImageLoader.bind(holder.image, resolvePhotoUrl(publication));

        holder.itemView.setOnClickListener(v -> clickListener.onPublicationClick(publication));
        holder.delete.setOnClickListener(v -> deleteListener.onPublicationDelete(publication));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private String resolvePhotoUrl(PublicationResponse publication) {
        if (publication.getCoverPhotoUrl() != null && !publication.getCoverPhotoUrl().isEmpty()) {
            return publication.getCoverPhotoUrl();
        }
        if (publication.getPhotos() != null && !publication.getPhotos().isEmpty()) {
            return publication.getPhotos().get(0);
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
