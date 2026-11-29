package ua.sumdu.bookcatalog.web;

import java.time.Instant;

/** Уніфіковане тіло відповіді з помилкою для всіх кодів 4xx/5xx. */
public record ApiError(Instant timestamp, int status, String error, String message, String path) {
}
