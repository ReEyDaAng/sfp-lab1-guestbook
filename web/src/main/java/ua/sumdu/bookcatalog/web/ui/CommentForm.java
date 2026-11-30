package ua.sumdu.bookcatalog.web.ui;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Об'єкт форми «Додати відгук» на сторінці книги (th:object="${commentForm}"). Лаб 9: автор — поточний користувач. */
public class CommentForm {

    @NotBlank
    @Size(max = 1000)
    private String text;

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }
}
