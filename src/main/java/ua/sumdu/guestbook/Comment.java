package ua.sumdu.guestbook;

/** Один відгук. Jackson серіалізує record у JSON за іменами компонентів. */
public record Comment(long id, String author, String text, String createdAt) {
}
