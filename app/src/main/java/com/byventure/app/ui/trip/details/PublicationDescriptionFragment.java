package com.byventure.app.ui.trip.details;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.byventure.app.R;
import com.byventure.app.databinding.FragmentPublicationDescriptionBinding;

/** Первая вкладка просмотра публикации: фото-заглушка, заголовок и описание. */
public class PublicationDescriptionFragment extends Fragment {

    private FragmentPublicationDescriptionBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentPublicationDescriptionBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Bundle args = getArguments();
        String title = args == null ? null : args.getString(TripDetailFragment.ARG_TITLE);
        String description = args == null ? null : args.getString(TripDetailFragment.ARG_DESCRIPTION);

        binding.tvPublicationAuthorTitle.setText(
                TripDetailFormat.textOr(title, getString(R.string.trip_detail_untitled)));

        if (TripDetailFormat.hasText(description)) {
            binding.tvPublicationBody.setText(description.trim());
            binding.tvPublicationBody.setTextColor(ContextCompat.getColor(
                    requireContext(), R.color.black));
        } else {
            binding.tvPublicationBody.setText(R.string.trip_detail_description_empty);
            binding.tvPublicationBody.setTextColor(ContextCompat.getColor(
                    requireContext(), R.color.secondary_text));
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
