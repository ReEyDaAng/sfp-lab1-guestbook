package ua.sumdu.bookcatalog.core.page;

import ua.sumdu.bookcatalog.core.error.ValidationException;

import java.util.Locale;

/** Поля, за якими дозволено сортувати каталог (білий список). */
public enum SortField {
    TITLE, AUTHOR, YEAR;

    public static SortField fromParam(String value) {
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Unknown sort field '" + value + "', allowed: title, author, year");
        }
    }
}
