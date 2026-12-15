package com.byventure.app.ui.auth;

import android.graphics.Color;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.byventure.app.R;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.databinding.FragmentAuthBinding;
import com.byventure.app.ui.auth.logic.AuthViewModel;
import com.byventure.app.ui.auth.logic.SimpleTextWatcher;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.textfield.TextInputEditText;

import java.util.Map;

public class AuthFragment extends Fragment {

    private FragmentAuthBinding binding;
    private AuthViewModel viewModel;
    private boolean loginLoading;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAuthBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(AuthViewModel.class);

        // Восстановление данных из ViewModel (до подключения слушателей)
        binding.etUsername.setText(viewModel.getLoginUsername());
        binding.etPassword.setText(viewModel.getLoginPassword());

        binding.etUsername.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            protected void onChanged(String text) {
                viewModel.setLoginUsername(text);
                binding.tilUsername.setError(null);
                updateButtonState();
            }
        });
        binding.etPassword.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            protected void onChanged(String text) {
                viewModel.setLoginPassword(text);
                binding.tilPassword.setError(null);
                updateButtonState();
            }
        });

        binding.etPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE && binding.btnLogin.isEnabled()) {
                binding.btnLogin.performClick();
                return true;
            }
            return false;
        });

        binding.btnLogin.setOnClickListener(v -> attemptLogin());

        viewModel.getLoginLoading().observe(getViewLifecycleOwner(), loading -> {
            loginLoading = Boolean.TRUE.equals(loading);
            updateButtonState();
        });

        viewModel.getLoginResult().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;

            if (result.isSuccess()) {
                viewModel.clearLoginResult();
                viewModel.clear();
                openTrips();
            } else {
                showLoginError(result.getError());
                viewModel.clearLoginResult();
            }
        });

        setupRegisterLink();
        updateButtonState();
    }

    private void attemptLogin() {
        if (loginLoading) return;
        binding.tilUsername.setError(null);
        binding.tilPassword.setError(null);
        viewModel.login();
    }

    /** Показывает ошибку входа: по полям, либо общим сообщением. */
    private void showLoginError(@Nullable ApiError error) {
        if (error == null) return;

        if (error.isNetworkError()) {
            Toast.makeText(requireContext(), R.string.auth_error_network, Toast.LENGTH_LONG).show();
            return;
        }

        Map<String, String> fields = error.getFieldErrors();
        String usernameError = fields.get("username");
        String passwordError = fields.get("password");
        if (usernameError != null) binding.tilUsername.setError(usernameError);
        if (passwordError != null) binding.tilPassword.setError(passwordError);

        if (usernameError == null && passwordError == null) {
            if (error.isInvalidCredentials()) {
                binding.tilUsername.setError(getString(R.string.auth_error_invalid_credentials));
            } else {
                Toast.makeText(requireContext(),
                        error.getMessage().isEmpty()
                                ? getString(R.string.auth_error_server)
                                : error.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    /** Переход на вкладку «Маршруты» с очисткой всего стека авторизации. */
    private void openTrips() {
        NavHostFragment.findNavController(this).navigate(
                R.id.tripsFragment,
                null,
                new NavOptions.Builder()
                        .setPopUpTo(R.id.nav_graph, true)
                        .setLaunchSingleTop(true)
                        .build()
        );
    }

    private void updateButtonState() {
        binding.btnLogin.setEnabled(!loginLoading
                && !textOf(binding.etUsername).isEmpty()
                && !textOf(binding.etPassword).isEmpty());
    }

    private void setupRegisterLink() {
        String prefix = getString(R.string.auth_no_account);
        String link = getString(R.string.auth_register_link);
        int linkColor = MaterialColors.getColor(binding.tvRegister, androidx.appcompat.R.attr.colorPrimary);

        SpannableString text = new SpannableString(prefix + " " + link);
        text.setSpan(new ClickableSpan() {
            @Override
            public void onClick(@NonNull View widget) {
                NavHostFragment.findNavController(AuthFragment.this)
                        .navigate(R.id.action_authFragment_to_registerFragment);
            }

            @Override
            public void updateDrawState(@NonNull TextPaint ds) {
                ds.setColor(linkColor);
                ds.setUnderlineText(false);
            }
        }, prefix.length(), text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        binding.tvRegister.setText(text);
        binding.tvRegister.setMovementMethod(LinkMovementMethod.getInstance());
        binding.tvRegister.setHighlightColor(Color.TRANSPARENT);
    }

    private String textOf(TextInputEditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}