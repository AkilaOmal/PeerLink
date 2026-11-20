
package backend.Service;

import backend.Model.Bookmark;
import backend.Model.Note;
import backend.Model.UserModel;
import backend.Repository.BookmarkRepository;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class BookmarkService {

    private final BookmarkRepository bookmarkRepository;

    public BookmarkService(BookmarkRepository bookmarkRepository) {
        this.bookmarkRepository = bookmarkRepository;
    }

    // Get all bookmarks belonging to a user
    public List<Bookmark> getUserBookmarks(UserModel user) {
        return bookmarkRepository.findByUser(user);
    }

    // Check whether a note is already bookmarked
    public boolean isBookmarked(UserModel user, Note note) {
        return bookmarkRepository.existsByUserAndNote(user, note);
    }

    // Save a bookmark
    public Bookmark saveBookmark(UserModel user, Note note) {

        Optional<Bookmark> existingBookmark =
                bookmarkRepository.findByUserAndNote(user, note);

        if (existingBookmark.isPresent()) {
            return existingBookmark.get();
        }

        Bookmark bookmark = new Bookmark(user, note);

        return bookmarkRepository.save(bookmark);
    }

    // Remove a bookmark
    public void removeBookmark(UserModel user, Note note) {

        bookmarkRepository.findByUserAndNote(user, note)
                .ifPresent(bookmarkRepository::delete);
    }
}

