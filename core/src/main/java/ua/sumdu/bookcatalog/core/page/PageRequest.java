package ua.sumdu.bookcatalog.core.page;

import ua.sumdu.bookcatalog.core.error.ValidationException;

import java.util.Objects;

/**
 * Параметри сторінки: номер (з 1), розмір і сортування.
 * Інваріанти перевіряються в конструкторі, тому некоректний PageRequest створити неможливо.
 */
public record PageRequest(int page, int size, SortField sortField, boolean ascending) {

    public static final int DEFAULT_PAGE = 1;
    public static final int DEFAULT_SIZE = 10;
    public static final int MAX_SIZE = 50;

    public PageRequest {
        if (page < 1) throw new ValidationException("Parameter 'page' must be >= 1");
        if (size < 1 || size > MAX_SIZE) throw new ValidationException("Parameter 'size' must be between 1 and " + MAX_SIZE);
        Objects.requireNonNull(sortField, "sortField");
    }

    /**
     * Створює запит із «сирих» параметрів; null означає значення за замовчуванням.
     * Формат sort: {@code field} або {@code field,asc|desc}, наприклад {@code year,desc}.
     */
    public static PageRequest of(Integer page, Integer size, String sort) {
        SortField field = SortField.TITLE;
        boolean asc = true;
        if (sort != null && !sort.isBlank()) {
            String[] parts = sort.split(",", -1);
            if (parts.length > 2) throw new ValidationException("Parameter 'sort' must look like 'field' or 'field,asc|desc'");
            field = SortField.fromParam(parts[0]);
            if (parts.length == 2) {
                String dir = parts[1].trim().toLowerCase();
                if (!dir.equals("asc") && !dir.equals("desc")) {
                    throw new ValidationException("Sort direction must be 'asc' or 'desc'");
                }
                asc = dir.equals("asc");
            }
        }
        return new PageRequest(page == null ? DEFAULT_PAGE : page, size == null ? DEFAULT_SIZE : size, field, asc);
    }

    /** Кількість записів, які треба пропустити (для OFFSET). */
    public long offset() {
        return (long) (page - 1) * size;
    }
}
