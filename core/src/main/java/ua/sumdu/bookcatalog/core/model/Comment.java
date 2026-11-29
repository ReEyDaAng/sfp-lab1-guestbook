package ua.sumdu.bookcatalog.core.model;

import java.time.Instant;

/** Відгук до книги. Час створення зберігається як Instant (UTC), щоб правило 24 годин не залежало від часового поясу. */
public record Comment(long id, long bookId, String author, String text, Instant createdAt) {
}
