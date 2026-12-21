package com.byventure.app.ui.auth.logic;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.byventure.app.data.remote.ApiCallback;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.data.remote.ApiResult;
import com.byventure.app.data.remote.dto.response.CheckAvailabilityResponse;
import com.byventure.app.data.remote.dto.response.UserResponse;
import com.byventure.app.data.repository.AuthRepository;

/**
 * Общая ViewModel для всех экранов авторизации (привязана к Activity),
 * данные переживают поворот экрана и переходы между фрагментами.
 *
 * Здесь же выполняются запросы к серверу:
 *  - проверка занятости логина/контакта перед регистрацией;
 *  - регистрация;
 *  - вход.
 */
public class AuthViewModel extends AndroidViewModel {

    private final AuthRepository authRepository;

    // Вход
    private String loginUsername = "";
    private String loginPassword = "";

    // Регистрация
    private String contact = "";   // телефон или email
    private String username = "";
    private String password = "";

    private final MutableLiveData<Boolean> loginLoading = new MutableLiveData<>(false);
    private final MutableLiveData<ApiResult<UserResponse>> loginResult = new MutableLiveData<>();

    private final MutableLiveData<Boolean> registerLoading = new MutableLiveData<>(false);
    private final MutableLiveData<ApiResult<UserResponse>> registerResult = new MutableLiveData<>();

    private final MutableLiveData<Boolean> checkLoading = new MutableLiveData<>(false);
    private final MutableLiveData<ApiResult<CheckAvailabilityResponse>> checkResult =
            new MutableLiveData<>();

    public AuthViewModel(@NonNull Application application) {
        super(application);
        authRepository = new AuthRepository(application);
    }

    public String getLoginUsername() { return loginUsername; }
    public void setLoginUsername(String v) { loginUsername = v; }

    public String getLoginPassword() { return loginPassword; }
    public void setLoginPassword(String v) { loginPassword = v; }

    public String getContact() { return contact; }
    public void setContact(String v) { contact = v; }

    public String getUsername() { return username; }
    public void setUsername(String v) { username = v; }

    public String getPassword() { return password; }
    public void setPassword(String v) { password = v; }

    // ---------- LiveData для экранов ----------

    public LiveData<Boolean> getLoginLoading() { return loginLoading; }
    public LiveData<ApiResult<UserResponse>> getLoginResult() { return loginResult; }
    public void clearLoginResult() { loginResult.setValue(null); }

    public LiveData<Boolean> getRegisterLoading() { return registerLoading; }
    public LiveData<ApiResult<UserResponse>> getRegisterResult() { return registerResult; }
    public void clearRegisterResult() { registerResult.setValue(null); }

    public LiveData<Boolean> getCheckLoading() { return checkLoading; }
    public LiveData<ApiResult<CheckAvailabilityResponse>> getCheckResult() { return checkResult; }
    public void clearCheckResult() { checkResult.setValue(null); }

    // ---------- Запросы ----------

    /** Вход с текущими значениями полей. */
    public void login() {
        if (Boolean.TRUE.equals(loginLoading.getValue())) return;

        final String name = loginUsername.trim();
        final String pass = loginPassword;
        if (name.isEmpty() || pass.isEmpty()) {
            loginResult.setValue(ApiResult.failure(
                    ApiError.local("Введите имя пользователя и пароль")));
            return;
        }

        loginLoading.setValue(true);
        loginResult.setValue(null);

        authRepository.login(name, pass, new ApiCallback<UserResponse>() {
            @Override
            public void onSuccess(UserResponse data) {
                loginLoading.setValue(false);
                loginResult.setValue(ApiResult.success(data));
            }

            @Override
            public void onError(ApiError error) {
                loginLoading.setValue(false);
                loginResult.setValue(ApiResult.failure(error));
            }
        });
    }

    /** Проверка логина и контакта перед переходом к вводу пароля. */
    public void checkAvailability(String usernameToCheck, String contactToCheck) {
        if (Boolean.TRUE.equals(checkLoading.getValue())) return;

        checkLoading.setValue(true);
        checkResult.setValue(null);

        authRepository.checkAvailability(usernameToCheck.trim(), contactToCheck.trim(),
                new ApiCallback<CheckAvailabilityResponse>() {
                    @Override
                    public void onSuccess(CheckAvailabilityResponse data) {
                        checkLoading.setValue(false);
                        checkResult.setValue(ApiResult.success(data));
                    }

                    @Override
                    public void onError(ApiError error) {
                        checkLoading.setValue(false);
                        checkResult.setValue(ApiResult.failure(error));
                    }
                });
    }

    /** Регистрация с текущими значениями полей. */
    public void register() {
        if (Boolean.TRUE.equals(registerLoading.getValue())) return;

        registerLoading.setValue(true);
        registerResult.setValue(null);

        authRepository.register(username.trim(), contact.trim(), password,
                new ApiCallback<UserResponse>() {
                    @Override
                    public void onSuccess(UserResponse data) {
                        registerLoading.setValue(false);
                        registerResult.setValue(ApiResult.success(data));
                    }

                    @Override
                    public void onError(ApiError error) {
                        registerLoading.setValue(false);
                        registerResult.setValue(ApiResult.failure(error));
                    }
                });
    }

    /** Очистка модели после успешной регистрации/входа. */
    public void clear() {
        loginUsername = "";
        loginPassword = "";
        contact = "";
        username = "";
        password = "";
    }

    // Правила валидации пароля

    public static boolean hasMinLength(String p) {
        return p.length() >= 8;
    }

    /** Есть хотя бы одна латинская буква и нет букв других алфавитов. */
    public static boolean hasLatinLetters(String p) {
        boolean hasLatin = false;
        for (int i = 0; i < p.length(); i++) {
            char c = p.charAt(i);
            if (Character.isLetter(c)) {
                boolean latin = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');
                if (!latin) return false;
                hasLatin = true;
            }
        }
        return hasLatin;
    }

    public static boolean hasDigits(String p) {
        for (int i = 0; i < p.length(); i++) {
            if (Character.isDigit(p.charAt(i))) return true;
        }
        return false;
    }

    public static boolean hasSpecialSymbols(String p) {
        for (int i = 0; i < p.length(); i++) {
            char c = p.charAt(i);
            if (!Character.isLetterOrDigit(c) && !Character.isWhitespace(c)) return true;
        }
        return false;
    }

    public static boolean isPasswordValid(String p) {
        return hasMinLength(p) && hasLatinLetters(p) && hasDigits(p) && hasSpecialSymbols(p);
    }
}
