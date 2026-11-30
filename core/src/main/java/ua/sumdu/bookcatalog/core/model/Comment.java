package ua.sumdu.bookcatalog.core.model;

import java.time.Instant;

/**
 * Відгук до книги. Час створення зберігається як Instant (UTC), щоб правило 24 годин не залежало від часового поясу.
 * Лаб 8: відгук належить користувачу (userId); author — його username для відображення.
 */
public record Comment(long id, long bookId, long userId, String author, String text, Instant createdAt) {
}
