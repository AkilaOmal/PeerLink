
import { Link } from "react-router-dom";
import "./Home.css";
import "./Note.css";
import Card from "./component";
import { useEffect, useState } from "react";

function Note() {
  const [notes, setNotes] = useState([]);
  const [savedNoteIds, setSavedNoteIds] = useState([]);
  const [ratingsByNote, setRatingsByNote] = useState({});
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  // Search and filter states
const [searchTerm, setSearchTerm] = useState("");
const [selectedYear, setSelectedYear] = useState("ALL");
const [selectedSemester, setSelectedSemester] = useState("ALL");
const [selectedNoteType, setSelectedNoteType] = useState("ALL");
const [selectedVisibility, setSelectedVisibility] = useState("ALL");
  // Get the logged-in user's information
const currentUserId = localStorage.getItem("userId");
const currentUserRole = localStorage.getItem("userRole");
// Filter notes based on search and selected filters
// Get academic years available in the uploaded notes
const availableYears = [
  ...new Set(
    notes
      .map((note) => note.academicYear)
      .filter((year) => year !== null && year !== undefined)
  )
].sort((a, b) => Number(a) - Number(b));
// Get semesters available in the uploaded notes
const availableSemesters = [
  ...new Set(
    notes
      .map((note) => note.semester)
      .filter((semester) => semester !== null && semester !== undefined)
  )
].sort((a, b) => Number(a) - Number(b));
const filteredNotes = notes.filter((note) => {
  const search = searchTerm.toLowerCase().trim();

  const matchesSearch =
    (note.title || "").toLowerCase().includes(search) ||
    (note.subject || "").toLowerCase().includes(search) ||
    (note.topic || "").toLowerCase().includes(search) ||
    (note.uploaderName || "").toLowerCase().includes(search);

  const matchesYear =
    selectedYear === "ALL" ||
    String(note.academicYear) === selectedYear;

  const matchesSemester =
    selectedSemester === "ALL" ||
    String(note.semester) === selectedSemester;

  const matchesNoteType =
    selectedNoteType === "ALL" ||
    note.noteType === selectedNoteType;

  const matchesVisibility =
    selectedVisibility === "ALL" ||
    (note.visibility || "").toUpperCase() === selectedVisibility;

  return (
    matchesSearch &&
    matchesYear &&
    matchesSemester &&
    matchesNoteType &&
    matchesVisibility
  );
});


  // Delete a note
  const handleDelete = async (id) => {
    const confirmed = window.confirm(
      "Are you sure you want to delete this note?"
    );
    const handleBookmark = async (noteId) => {
  if (!currentUserId) {
    alert("Please log in to save notes.");
    return;
  }

  const isSaved = savedNoteIds.includes(noteId);

  try {
    const response = await fetch(
      `http://localhost:8080/api/bookmarks/${noteId}`,
      {
        method: isSaved ? "DELETE" : "POST",
        credentials: "include"
      }
    );

    if (response.ok) {
      if (isSaved) {
        setSavedNoteIds((previousIds) =>
          previousIds.filter((id) => id !== noteId)
        );
      } else {
        setSavedNoteIds((previousIds) => [...previousIds, noteId]);
      }
    } else {
      alert("Unable to update your saved notes.");
    }
  } catch (error) {
    console.error("Bookmark error:", error);
    alert("Something went wrong while updating your saved notes.");
  }
};

    if (!confirmed) {
      return;
    }

    try {
      const response = await fetch(
        `http://localhost:8080/api/notes/${id}`,
        {
          method: "DELETE",
          credentials: "include"
        }
      );

      if (!response.ok) {
        throw new Error("Failed to delete note.");
      }

      // Remove the deleted note from the frontend
      setNotes((previousNotes) =>
        previousNotes.filter((note) => note.id !== id)
      );

      alert("Note deleted successfully!");

    } catch (error) {
      console.error("Delete error:", error);
      alert("Unable to delete this note. You may not have permission.");
    }
  };

const handleBookmark = async (noteId) => {
  if (!currentUserId) {
    alert("Please log in to save notes.");
    return;
  }

  const isSaved = savedNoteIds.includes(noteId);

  try {
    const response = await fetch(
      `http://localhost:8080/api/bookmarks/${noteId}`,
      {
        method: isSaved ? "DELETE" : "POST",
        credentials: "include"
      }
    );

    if (response.ok) {
      if (isSaved) {
        setSavedNoteIds((previousIds) =>
          previousIds.filter((id) => id !== noteId)
        );
      } else {
        setSavedNoteIds((previousIds) => [...previousIds, noteId]);
      }
    } else {
      alert("Unable to update your saved notes.");
    }
  } catch (error) {
    console.error("Bookmark error:", error);
    alert("Something went wrong while updating your saved notes.");
  }
};

useEffect(() => {
  const fetchBookmarks = async () => {
    try {
      const response = await fetch("http://localhost:8080/api/bookmarks", {
        credentials: "include"
      });

      if (response.ok) {
        const data = await response.json();

        setSavedNoteIds(data.map((note) => note.id));
      }
    } catch (error) {
      console.error("Error loading bookmarks:", error);
    }
  };

  if (currentUserId) {
    fetchBookmarks();
  }
}, [currentUserId]);

useEffect(() => {
  const fetchBookmarks = async () => {
    try {
      const response = await fetch(
        "http://localhost:8080/api/bookmarks",
        {
          credentials: "include"
        }
      );

      if (response.ok) {
        const data = await response.json();

        setSavedNoteIds(data.map((note) => note.id));
      }
    } catch (error) {
      console.error("Error loading bookmarks:", error);
    }
  };

  if (currentUserId) {
    fetchBookmarks();
  }
}, [currentUserId]);


  // Fetch notes from the Spring Boot backend
  useEffect(() => {
    fetch("http://localhost:8080/api/notes", {
    credentials: "include"
})
      .then((response) => {
        if (!response.ok) {
          throw new Error("Failed to fetch notes.");
        }

        return response.json();
      })
      .then((data) => {
        setNotes(data);
      })
      .catch((err) => {
        console.error("Error fetching notes:", err);
        setError("Unable to load notes. Please try again.");
      })
      .finally(() => {
        setLoading(false);
      });
  }, []);
  // Fetch rating summaries for all notes
useEffect(() => {
  const fetchAllRatings = async () => {
    try {
      const ratingResults = await Promise.all(
        notes.map(async (note) => {
          try {
            const response = await fetch(
              `http://localhost:8080/api/notes/${note.id}/ratings`,
              { credentials: "include" }
            );

            if (!response.ok) {
              throw new Error("Unable to fetch rating.");
            }

            const data = await response.json();

            return {
              noteId: note.id,
              averageRating: data.averageRating,
              totalRatings: data.totalRatings
            };
          } catch (error) {
            console.error(
              `Rating error for note ${note.id}:`,
              error
            );

            return {
              noteId: note.id,
              averageRating: 0,
              totalRatings: 0
            };
          }
        })
      );

      const ratingsMap = {};

      ratingResults.forEach((rating) => {
        ratingsMap[rating.noteId] = {
          averageRating: rating.averageRating,
          totalRatings: rating.totalRatings
        };
      });

      setRatingsByNote(ratingsMap);

    } catch (error) {
      console.error("Error fetching note ratings:", error);
    }
  };

  if (notes.length > 0) {
    fetchAllRatings();
  }
}, [notes]);

  return (
    <div className="home-page">
      <header className="home-header">
        <Link className="home-brand" to="/" aria-label="PeerLink home">
          Peer<span>Link</span>
        </Link>

        <nav className="home-nav" aria-label="Main navigation">
          <Link className="home-nav-link" to="/">
            Home
          </Link>

          <Link className="home-nav-link" to="/notes">
            Notes
          </Link>

          <a className="home-nav-link" href="#learning">
            Courses
          </a>

          <a className="home-nav-link" href="#about">
            About
          </a>
        </nav>

        <div className="home-header-actions">
          <Link className="home-login-button" to="/login">
            Login
          </Link>

          <Link className="home-register-link" to="/register">
            Go to Register
          </Link>
        </div>
      </header>

      <main>
        <section id="learning">
          <div className="home-hero-copy">
            <div className="container">
              <div className="notes-filter-section">

  <h2>Explore Study Notes</h2>
  <p>Search and filter notes to find the learning materials you need.</p>

  {/* Search bar */}
  <input
    type="text"
    className="notes-search-input"
    placeholder="Search by title, module, topic or uploader..."
    value={searchTerm}
    onChange={(e) => setSearchTerm(e.target.value)}
  />

  {/* Filter controls */}
  <div className="notes-filter-controls">

    <select
  value={selectedYear}
  onChange={(e) => setSelectedYear(e.target.value)}
>
  <option value="ALL">All Academic Years</option>

  {availableYears.map((year) => (
    <option key={year} value={String(year)}>
      Year {year}
    </option>
  ))}
  
</select>


    <select
  value={selectedSemester}
  onChange={(e) => setSelectedSemester(e.target.value)}
>
  <option value="ALL">All Semesters</option>

  {availableSemesters.map((semester) => (
    <option key={semester} value={String(semester)}>
      Semester {semester}
    </option>
  ))}
</select>

    <select
      value={selectedNoteType}
      onChange={(e) => setSelectedNoteType(e.target.value)}
    >
      <option value="ALL">All Note Types</option>
      {Array.from(
        new Set(notes.map((note) => note.noteType).filter(Boolean))
      ).map((type) => (
        <option key={type} value={type}>{type}</option>
      ))}
    </select>

    <select
      value={selectedVisibility}
      onChange={(e) => setSelectedVisibility(e.target.value)}
    >
      <option value="ALL">All Visibility</option>
      <option value="PUBLIC">Public</option>
      <option value="PRIVATE">Private</option>
    </select>

    <button
      type="button"
      onClick={() => {
        setSearchTerm("");
        setSelectedYear("ALL");
        setSelectedSemester("ALL");
        setSelectedNoteType("ALL");
        setSelectedVisibility("ALL");
      }}
    >
      Clear Filters
    </button>

  </div>
</div>

              <div className="card-container">
                {!loading && !error && (
  <p className="notes-results-count">
    Showing {filteredNotes.length} of {notes.length} notes
  </p>
)}

                {loading && <p>Loading notes...</p>}

                {error && <p>{error}</p>}

                {!loading && !error && notes.length === 0 && (
                  <p>No notes have been uploaded yet.</p>
                )}


{!loading && !error && filteredNotes.length === 0 && (
  <p>No matching notes found. Try changing your search or filters.</p>
)}

{!loading && !error && filteredNotes.map((note) => {
  const isOwner =
    String(note.uploaderId) === String(currentUserId);

  const isAdmin = currentUserRole === "ADMIN";

  return (
    <Card
      key={note.id}
      id={note.id}
      catagory={note.title}
      module={note.subject}
      topic={note.topic}
      name={note.uploaderName}
      email={note.uploaderEmail}
      onDelete={handleDelete}
      canDelete={isOwner || isAdmin}
      isSaved={savedNoteIds.includes(note.id)}
onBookmark={handleBookmark}
averageRating={
  ratingsByNote[note.id]?.averageRating ?? 0
}
totalRatings={
  ratingsByNote[note.id]?.totalRatings ?? 0
}
    />
  );
})}



              </div>

            </div>
          </div>
        </section>
      </main>
    </div>
  );
}

export default Note;

