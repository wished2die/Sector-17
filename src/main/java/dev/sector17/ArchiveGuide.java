package dev.sector17;

import com.klikli_dev.modonomicon.client.gui.BookGuiManager;
import com.klikli_dev.modonomicon.client.gui.book.BookAddress;
import com.klikli_dev.modonomicon.client.gui.book.entry.BookEntryScreen;
import com.klikli_dev.modonomicon.data.BookDataManager;
import java.lang.ref.WeakReference;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.ScreenEvent;

/** Adds a brief paper shadow over Modonomicon's existing page transition. */
final class ArchiveGuide {
    private static final Identifier BOOK = Sector.id("archive_guide");
    private static final long TURN_DURATION_NS = 180_000_000L;
    private static WeakReference<BookEntryScreen> lastScreen = new WeakReference<>(null);
    private static int page;
    private static long turnedAt;
    private static boolean forward;

    static boolean open() {
        var book = BookDataManager.get().getBook(BOOK);
        if (book == null || !book.isLeaflet() || book.getEntry(book.getLeafletEntry()) == null) return false;
        BookGuiManager.get().openBook(BookAddress.defaultFor(BOOK));
        return true;
    }

    static void renderPageTurn(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof BookEntryScreen book) || !BOOK.equals(book.getBook().getId())) return;

        int currentPage = book.getCurrentPageNumber();
        long now = System.nanoTime();
        if (book != lastScreen.get()) {
            lastScreen = new WeakReference<>(book);
            page = currentPage;
            turnedAt = 0;
            return;
        }
        if (currentPage != page) {
            forward = currentPage > page;
            page = currentPage;
            turnedAt = now;
        }
        long elapsed = now - turnedAt;
        if (turnedAt == 0 || elapsed >= TURN_DURATION_NS) return;

        float progress = (float) elapsed / TURN_DURATION_NS;
        int alpha = Math.round(44 * (1 - progress));
        int fold = book.getBookLeft() + 136;
        int edge = fold + Math.round((forward ? 100 : -100) * (1 - progress));
        int top = book.getBookTop() + 12;
        event.getGuiGraphics().fill(edge - 3, top, edge + 3, top + 152, (alpha << 24) | 0x332618);
    }
}
