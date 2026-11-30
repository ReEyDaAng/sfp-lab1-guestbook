package ua.sumdu.bookcatalog.core.model;

/** Лаб 9: результат реєстрації; confirmationCode == null, якщо підтвердження e-mail вимкнено. */
public record Registration(User user, String email, String confirmationCode) {

    public boolean needsConfirmation() {
        return confirmationCode != null;
    }
}
