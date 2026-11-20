
import { useEffect, useState } from "react";
import "./Home.css";
import "./Note.css";
import Card from "./component";
import Navbar from "../Components/Navbar";

function SavedNotes() {
  const [savedNotes, setSavedNotes] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [ratingsByNote, setRatingsByNote] = useState({});

  // Fetch saved notes
  useEffect(() => {
    const fetchSavedNotes = async () => {
      try {
        const response = await fetch(
          "http://localhost:8080/api/bookmarks",
          { credentials: "include" }
        );

        if (!response.ok) {
          if (response.status === 401) {
            setError("Please log in to view your saved notes.");
          } else {
            setError("Unable to load your saved notes.");
          }
          return;
        }

        const data = await response.json();
        setSavedNotes(data);
      } catch (error) {
        console.error("Error loading saved notes:", error);
        setError("Something went wrong while loading your saved notes.");
      } finally {
        setLoading(false);
      }
    };

    fetchSavedNotes();
  }, []);

  // Fetch ratings for saved notes
  useEffect(() => {
    const fetchSavedNoteRatings = async () => {
      const ratingResults = await Promise.all(
        savedNotes.map(async (note) => {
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
    };

    if (savedNotes.length > 0) {
      fetchSavedNoteRatings();
    }
  }, [savedNotes]);

  // Remove a saved note
  const handleRemoveBookmark = async (noteId) => {
    try {
      const response = await fetch(
        `http://localhost:8080/api/bookmarks/${noteId}`,
        {
          method: "DELETE",
          credentials: "include"
        }
      );

      if (response.ok) {
        setSavedNotes((previousNotes) =>
          previousNotes.filter((note) => note.id !== noteId)
        );
      } else if (response.status === 401) {
        alert("Your session has expired. Please log in again.");
      } else {
        alert("Unable to remove this saved note.");
      }
    } catch (error) {
      console.error("Error removing bookmark:", error);
      alert("Something went wrong while removing the saved note.");
    }
  };

  return (
    <div className="home-page">
      <Navbar />

      <main>
        <section id="learning">
          <div className="home-hero-copy">
            <div className="container">

              <div className="notes-filter-section">
                <h2>My Saved Notes</h2>
                <p>
                  Keep your favourite study materials together
                  and access them whenever you need.
                </p>
              </div>

              <div className="card-container">
                {loading && <p>Loading your saved notes...</p>}

                {!loading && error && <p>{error}</p>}

                {!loading && !error && savedNotes.length === 0 && (
                  <p>You haven't saved any notes yet.</p>
                )}

                {!loading && !error && savedNotes.map((note) => (
                  <Card
                    key={note.id}
                    id={note.id}
                    catagory={note.title}
                    module={note.subject}
                    topic={note.topic}
                    name={note.uploaderName}
                    email={note.uploaderEmail}
                    isSaved={true}
                    onBookmark={handleRemoveBookmark}
                    canDelete={false}
                    averageRating={
                      ratingsByNote[note.id]?.averageRating ?? 0
                    }
                    totalRatings={
                      ratingsByNote[note.id]?.totalRatings ?? 0
                    }
                  />
                ))}
              </div>

            </div>
          </div>
        </section>
      </main>
    </div>
  );
}

export default SavedNotes;
