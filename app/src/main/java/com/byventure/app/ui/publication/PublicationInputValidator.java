package com.byventure.app.ui.publication;

import androidx.annotation.Nullable;

/**
 * Проверка полей публикации без языковых ограничений:
 * кириллица, пробелы, знаки препинания и переносы строк допустимы.
 */
public final class PublicationInputValidator {

    public static final int MAX_TITLE_LENGTH = 120;
    public static final int MAX_CAPTION_LENGTH = 255;

    public enum Error {
        TITLE_REQUIRED,
        TITLE_TOO_LONG,
        CAPTION_TOO_LONG
    }

    private PublicationInputValidator() {
    }

    @Nullable
    public static Error validateTitle(@Nullable String rawTitle) {
        String title = normalizeTitle(rawTitle);
        if (title.isEmpty()) {
            return Error.TITLE_REQUIRED;
        }
        if (title.length() > MAX_TITLE_LENGTH) {
            return Error.TITLE_TOO_LONG;
        }
        return null;
    }

    @Nullable
    public static Error validateCaption(@Nullable String rawCaption) {
        if (rawCaption != null && rawCaption.length() > MAX_CAPTION_LENGTH) {
            return Error.CAPTION_TOO_LONG;
        }
        return null;
    }

    public static String normalizeTitle(@Nullable String rawTitle) {
        return rawTitle == null ? "" : rawTitle.trim();
    }

    /** Не обрезает пробелы и переносы строк, чтобы подпись сохранилась как введена. */
    @Nullable
    public static String normalizeDescription(@Nullable String rawCaption) {
        if (rawCaption == null || rawCaption.trim().isEmpty()) {
            return null;
        }
        return rawCaption;
    }
}
