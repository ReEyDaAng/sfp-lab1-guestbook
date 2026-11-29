package ua.sumdu.bookcatalog.web.ui;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Об'єкт форми «Додати книгу» (form backing object) для th:object="${book}".
 * Поля відповідають моделі Book з core, але мають сетери — Spring MVC заповнює їх з параметрів POST
 * (data binding), а анотації Bean Validation перевіряють введення ще до звернення до домену.
 * Тексти помилок беруться з messages*.properties за кодами NotBlank.book.title, Size.book.title тощо.
 */
public class BookForm {

    @NotBlank
    @Size(max = 200)
    private String title;

    @NotBlank
    @Size(max = 200)
    private String author;

    @NotNull
    @Min(1)
    @Max(9999)
    private Integer year;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public Integer getYear() {
        return year;
    }

    public void setYear(Integer year) {
        this.year = year;
    }
}
