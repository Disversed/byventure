package com.byventure.app.ui.auth;

import android.os.Bundle;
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
import com.byventure.app.databinding.FragmentPasswordBinding;
import com.byventure.app.ui.auth.logic.AuthViewModel;
import com.byventure.app.ui.auth.logic.SimpleTextWatcher;

import java.util.Map;

public class PasswordFragment extends Fragment {

    private FragmentPasswordBinding binding;
    private AuthViewModel viewModel;
    private boolean registering;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentPasswordBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(AuthViewModel.class);

        binding.btnBack.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());

        // Восстановление пароля из ViewModel
        binding.etPassword.setText(viewModel.getPassword());

        binding.etPassword.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            protected void onChanged(String text) {
                viewModel.setPassword(text);
                validatePassword(text);
            }
        });

        binding.etPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO && binding.btnNext.isEnabled()) {
                binding.btnNext.performClick();
                return true;
            }
            return false;
        });

        binding.btnNext.setOnClickListener(v -> onNextClicked());

        viewModel.getRegisterLoading().observe(getViewLifecycleOwner(), loading -> {
            registering = Boolean.TRUE.equals(loading);
            validatePassword(viewModel.getPassword());
        });

        viewModel.getRegisterResult().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;

            if (result.isSuccess()) {
                viewModel.clearRegisterResult();
                viewModel.clear();
                openTrips();
            } else {
                showRegisterError(result.getError());
                viewModel.clearRegisterResult();
            }
        });

        validatePassword(viewModel.getPassword());
    }

    private void showRegisterError(@Nullable ApiError error) {
        if (error == null) return;

        if (error.isNetworkError()) {
            Toast.makeText(requireContext(), R.string.auth_error_network, Toast.LENGTH_LONG).show();
            return;
        }

        Map<String, String> fields = error.getFieldErrors();
        String passwordError = fields.get("password");
        if (passwordError != null) {
            binding.tilPassword.setError(passwordError);
        }

        // Ошибки логина/контакта относятся к предыдущим экранам,
        // поэтому показываем их общим сообщением.
        if (passwordError == null) {
            Toast.makeText(requireContext(),
                    error.getMessage().isEmpty()
                            ? getString(R.string.auth_error_server)
                            : error.getMessage(),
                    Toast.LENGTH_LONG).show();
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

    /** Проверяю на каждый введенный символ. */
    private void validatePassword(String password) {
        boolean valid = AuthViewModel.isPasswordValid(password);
        binding.btnNext.setEnabled(valid && !registering);

        if (valid) {
            // Пароль правильный — убирать и ошибку, и helper text
            binding.tilPassword.setError(null);
            binding.tilPassword.setHelperText(null);
        } else if (password.isEmpty()) {
            // Поле пустое — показать стандартную подсказку с требованиями
            binding.tilPassword.setError(null);
            binding.tilPassword.setHelperText(getString(R.string.password_helper));
        } else {
            // Пароль вводится, но еще не соответствует требованиям — показать ошибки
            binding.tilPassword.setHelperText(null);
            binding.tilPassword.setError(buildErrorText(password));
        }
    }

    /** Показываются только те требования, которые еще не выполнены */
    private String buildErrorText(String password) {
        StringBuilder sb = new StringBuilder(getString(R.string.password_error_header));
        if (!AuthViewModel.hasMinLength(password)) {
            sb.append("\n• ").append(getString(R.string.password_req_length));
        }
        if (!AuthViewModel.hasLatinLetters(password)) {
            sb.append("\n• ").append(getString(R.string.password_req_latin));
        }
        if (!AuthViewModel.hasDigits(password)) {
            sb.append("\n• ").append(getString(R.string.password_req_digits));
        }
        if (!AuthViewModel.hasSpecialSymbols(password)) {
            sb.append("\n• ").append(getString(R.string.password_req_special));
        }
        return sb.toString();
    }

    private void onNextClicked() {
        if (registering) return;
        binding.tilPassword.setError(null);
        // Логин и контакт уже лежат в AuthViewModel (заполнены на предыдущем экране).
        viewModel.register();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}