package ua.sumdu.bookcatalog.core.error;

import java.util.List;

/** Лаб 10 (+20 %): текст відгуку містить заборонені слова (у web-шарі → 400 Bad Request). */
public class InappropriateCommentException extends ValidationException {

    private final List<String> words;

    public InappropriateCommentException(List<String> words) {
        super("Коментар містить заборонені слова: " + String.join(", ", words));
        this.words = List.copyOf(words);
    }

    public List<String> words() {
        return words;
    }
}
