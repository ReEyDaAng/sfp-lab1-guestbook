package ua.sumdu.bookcatalog.core.page;

import org.junit.jupiter.api.Test;
import ua.sumdu.bookcatalog.core.error.ValidationException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PageRequestTest {

    @Test
    void defaultsAreApplied() {
        PageRequest r = PageRequest.of(null, null, null);
        assertEquals(1, r.page());
        assertEquals(10, r.size());
        assertEquals(SortField.TITLE, r.sortField());
        assertTrue(r.ascending());
        assertEquals(0, r.offset());
    }

    @Test
    void sortWithDirectionIsParsed() {
        PageRequest r = PageRequest.of(3, 5, "Year,DESC");
        assertEquals(SortField.YEAR, r.sortField());
        assertFalse(r.ascending());
        assertEquals(10, r.offset());
    }

    @Test
    void invalidValuesAreRejected() {
        assertThrows(ValidationException.class, () -> PageRequest.of(0, 10, null));
        assertThrows(ValidationException.class, () -> PageRequest.of(1, 0, null));
        assertThrows(ValidationException.class, () -> PageRequest.of(1, 51, null));
        assertThrows(ValidationException.class, () -> PageRequest.of(1, 10, "price"));
        assertThrows(ValidationException.class, () -> PageRequest.of(1, 10, "title,up"));
        assertThrows(ValidationException.class, () -> PageRequest.of(1, 10, "title,asc,x"));
    }

    @Test
    void totalPagesAreRoundedUp() {
        Page<String> p = Page.of(List.of("a", "b"), PageRequest.of(4, 5, null), 17);
        assertEquals(4, p.totalPages());
        assertEquals(Page.of(List.of(), PageRequest.of(1, 5, null), 0).totalPages(), 0);
    }
}
