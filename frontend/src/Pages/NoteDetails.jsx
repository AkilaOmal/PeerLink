
import { Link, useParams, useNavigate } from "react-router-dom";
import { useEffect, useState } from "react";
import axios from "axios";
import "./NoteDetails.css";

function NoteDetails() {
  const { id } = useParams();
  const navigate = useNavigate();
  // Comments state
const [comments, setComments] = useState([]);
const [commentText, setCommentText] = useState("");

// Rating state
const [averageRating, setAverageRating] = useState(0);
const [totalRatings, setTotalRatings] = useState(0);
const [myRating, setMyRating] = useState(null);
const [submittingComment, setSubmittingComment] = useState(false);
  const handleDownload = async () => {
  try {
    const response = await axios.get(
      `http://localhost:8080/api/notes/${id}/download`,
      {
        withCredentials: true,
        responseType: "blob",
      }
    );

    // Create a temporary download link
    const fileURL = window.URL.createObjectURL(
      new Blob([response.data])
    );

    const link = document.createElement("a");
    link.href = fileURL;
    link.download = note.fileName || "PeerLink-Note";
    document.body.appendChild(link);
    link.click();

    // Clean up
    link.remove();
    window.URL.revokeObjectURL(fileURL);

  } catch (error) {
    if (error.response?.status === 401) {
      alert("Please log in before downloading notes.");
      navigate("/login");
    } else {
      alert("Unable to download this note. Please try again.");
      console.error("Download error:", error);
    }
  }
};

  const [note, setNote] = useState(null);
const [loading, setLoading] = useState(true);
const [error, setError] = useState("");

const [editMode, setEditMode] = useState(false);

const [formData, setFormData] = useState({
  title: "",
  subject: "",
  topic: "",
  academicYear: "",
  semester: "",
  noteType: "",
  description: "",
  visibility: "PUBLIC"
});

const currentUserId = localStorage.getItem("peerlinkUserId");
const currentUserRole = localStorage.getItem("peerlinkRole");

// Handle changes made to the edit form
const handleInputChange = (event) => {
  const { name, value } = event.target;

  setFormData((previousData) => ({
    ...previousData,
    [name]: value
  }));
};

// Save the updated note
const handleUpdate = async (event) => {
  event.preventDefault();

  try {
    const response = await axios.put(
      `http://localhost:8080/api/notes/${id}`,
      {
        ...formData,
        academicYear: Number(formData.academicYear),
        semester: Number(formData.semester)
      },
      {
        withCredentials: true
      }
    );

    setNote(response.data);
    setEditMode(false);

    alert("Note updated successfully!");

  } catch (error) {
    console.error("Update error:", error);

    if (error.response?.status === 401) {
      alert("Please log in to edit this note.");
      navigate("/login");
    } else if (error.response?.status === 403) {
      alert("You do not have permission to edit this note.");
    } else {
      alert("Unable to update this note. Please try again.");
    }
  }
};

// Submit a new comment
const handleAddComment = async (event) => {
  event.preventDefault();

  if (!commentText.trim()) {
    alert("Please enter a comment.");
    return;
  }

  try {
    setSubmittingComment(true);

    const response = await axios.post(
      `http://localhost:8080/api/notes/${id}/comments`,
      {
        content: commentText.trim()
      },
      {
        withCredentials: true
      }
    );

    // Add the new comment to the existing comments
    setComments((previousComments) => [
      response.data,
      ...previousComments
    ]);

    // Clear the comment input
    setCommentText("");

    alert("Comment added successfully!");

  
} catch (error) {
  console.error("Comment submission error:", error);

  const status = error.response?.status;
  const serverMessage = error.response?.data?.message;

  if (status === 401) {
    alert("Please log in to comment on notes.");
    navigate("/login");

  } else if (status === 403) {
    alert("You do not have permission to comment on this note.");

  } else if (serverMessage) {
    alert(serverMessage);

  } else {
    alert("Unable to add your comment. Please try again.");
  }


  } finally {
    setSubmittingComment(false);
  }
};


// Submit or update a rating
const handleRating = async (score) => {
  try {
    const response = await axios.post(
      `http://localhost:8080/api/notes/${id}/ratings`,
      {
        score: score
      },
      {
        withCredentials: true
      }
    );

    // Update the student's selected rating
    setMyRating(response.data.score);

    // Refresh the rating summary
    const ratingsResponse = await axios.get(
      `http://localhost:8080/api/notes/${id}/ratings`,
      {
        withCredentials: true
      }
    );

    setAverageRating(ratingsResponse.data.averageRating);
    setTotalRatings(ratingsResponse.data.totalRatings);

    alert("Your rating has been saved!");

  } catch (error) {
    console.error("Rating submission error:", error);

    if (error.response?.status === 401) {
      alert("Please log in to rate this note.");
      navigate("/login");
    } else if (error.response?.status === 403) {
      alert("You do not have permission to rate this note.");
    } else {
      alert("Unable to save your rating. Please try again.");
    }
  }
};

 // Delete a comment
const handleDeleteComment = async (commentId) => {
  const confirmDelete = window.confirm(
    "Are you sure you want to delete this comment?"
  );

  if (!confirmDelete) {
    return;
  }

  try {
    await axios.delete(
      `http://localhost:8080/api/notes/${id}/comments/${commentId}`,
      {
        withCredentials: true
      }
    );

    // Remove the deleted comment from the displayed list
    setComments((previousComments) =>
      previousComments.filter(
        (comment) => comment.id !== commentId
      )
    );

    alert("Comment deleted successfully!");

  } catch (error) {
    console.error("Comment deletion error:", error);

    if (error.response?.status === 401) {
      alert("Please log in to delete comments.");
      navigate("/login");
    } else if (error.response?.status === 403) {
      alert("You do not have permission to delete this comment.");
    } else {
      alert("Unable to delete this comment. Please try again.");
    }
  }
};


  useEffect(() => {
    fetch(`http://localhost:8080/api/notes/${id}`, {
    credentials: "include"
})
      .then((response) => {
        if (!response.ok) {
          throw new Error("Note not found.");
        }

        return response.json();
      })
      .then((data) => {
  setNote(data);

  setFormData({
    title: data.title || "",
    subject: data.subject || "",
    topic: data.topic || "",
    academicYear: data.academicYear || "",
    semester: data.semester || "",
    noteType: data.noteType || "",
    description: data.description || "",
    visibility: data.visibility || "PUBLIC"
  });
})
      .catch((err) => {
        console.error("Error fetching note:", err);
        setError("Unable to load this note.");
      })
      .finally(() => {
        setLoading(false);
      });
  }, [id]);

// Fetch comments and ratings for the current note
useEffect(() => {
  const fetchCommentsAndRatings = async () => {
    try {
      // Fetch comments
      const commentsResponse = await axios.get(
        `http://localhost:8080/api/notes/${id}/comments`,
        {
          withCredentials: true
        }
      );

      setComments(commentsResponse.data);

    } catch (error) {
      console.error("Error fetching comments:", error);
      setComments([]);
    }

    try {
      // Fetch rating summary
      const ratingsResponse = await axios.get(
        `http://localhost:8080/api/notes/${id}/ratings`,
        {
          withCredentials: true
        }
      );

      setAverageRating(ratingsResponse.data.averageRating);
      setTotalRatings(ratingsResponse.data.totalRatings);
      setMyRating(ratingsResponse.data.myRating);

    } catch (error) {
      console.error("Error fetching ratings:", error);
    }
  };

  fetchCommentsAndRatings();
}, [id]);


  if (loading) {
    return <p>Loading note details...</p>;
  }

  if (error) {
    return (
      <div>
        <p>{error}</p>
        <Link to="/notes">Back to Notes</Link>
      </div>
    );
  }

  return (
    <div className="home-page">
      <header className="home-header">
        <Link className="home-brand" to="/" aria-label="PeerLink home">
          Peer<span>Link</span>
        </Link>

        <nav className="home-nav">
          <Link className="home-nav-link" to="/">Home</Link>
          <Link className="home-nav-link" to="/notes">Notes</Link>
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

      <main className="container">
        
<div className="note-details">

  {(String(note.uploaderId) === String(currentUserId) ||
    currentUserRole === "ADMIN") && (
    <>
      {!editMode ? (
        <button
          type="button"
          onClick={() => setEditMode(true)}
        >
          Edit Note
        </button>
      ) : (
        <form onSubmit={handleUpdate}>
          <h2>Edit Note</h2>

          <label>Note Category</label>
          <input
            type="text"
            name="title"
            value={formData.title}
            onChange={handleInputChange}
            required
          />

          <label>Module</label>
          <input
            type="text"
            name="subject"
            value={formData.subject}
            onChange={handleInputChange}
            required
          />

          <label>Topic</label>
          <input
            type="text"
            name="topic"
            value={formData.topic}
            onChange={handleInputChange}
            required
          />

          <label>Academic Year</label>
          <input
            type="number"
            name="academicYear"
            value={formData.academicYear}
            onChange={handleInputChange}
            required
          />

          <label>Semester</label>
          <input
            type="number"
            name="semester"
            value={formData.semester}
            onChange={handleInputChange}
            required
          />

          <label>Note Type</label>
          <input
            type="text"
            name="noteType"
            value={formData.noteType}
            onChange={handleInputChange}
            required
          />

          <label>Description</label>
          <textarea
            name="description"
            value={formData.description}
            onChange={handleInputChange}
          />

          <label>Visibility</label>
          <select
            name="visibility"
            value={formData.visibility}
            onChange={handleInputChange}
          >
            <option value="PUBLIC">Public</option>
            <option value="PRIVATE">Private</option>
          </select>

          <button type="submit">Save Changes</button>

          <button
            type="button"
            onClick={() => {
              setEditMode(false);
              setFormData({
                title: note.title || "",
                subject: note.subject || "",
                topic: note.topic || "",
                academicYear: note.academicYear || "",
                semester: note.semester || "",
                noteType: note.noteType || "",
                description: note.description || "",
                visibility: note.visibility || "PUBLIC"
              });
            }}
          >
            Cancel
          </button>
        </form>
      )}
    </>
  )}

  {!editMode && (
    <>
      <h1>Note Details</h1>

      <div>
        <strong>Note Category:</strong>
        <p>{note.title}</p>
      </div>

      <div>
        <strong>Module:</strong>
        <p>{note.subject}</p>
      </div>

      <div>
        <strong>Topic:</strong>
        <p>{note.topic}</p>
      </div>

      <div>
        <strong>Academic Year:</strong>
        <p>{note.academicYear}</p>
      </div>

      <div>
        <strong>Semester:</strong>
        <p>{note.semester}</p>
      </div>

      <div>
        <strong>Note Type:</strong>
        <p>{note.noteType}</p>
      </div>

      <div>
        <strong>Description:</strong>
        <p>{note.description || "No description provided."}</p>
      </div>

      <div>
        <strong>Uploaded File:</strong>
        <p>{note.fileName || "No file available."}</p>

        {note.filePath && (
          <button type="button" onClick={handleDownload}>
            Download Note
          </button>
        )}
      </div>

      <Link to="/notes">Back to Notes</Link>
    </>
  )}

{!editMode && (
  <div className="feedback-section">

    {/* Rating Section */}
    <div className="rating-section">
      <h2>Rate This Note</h2>

      <p>
        Average Rating: {averageRating.toFixed(1)} / 5
      </p>

      <p>
        {totalRatings} student ratings
      </p>

      {currentUserId ? (
  <div className="star-rating">
    {[1, 2, 3, 4, 5].map((star) => (
          <button
            key={star}
            type="button"
            className={
              myRating !== null && star <= myRating
                ? "star-button selected"
                : "star-button"
            }
            onClick={() => handleRating(star)}
            title={`Rate ${star} out of 5`}
          >
            ★
          </button>
        ))}
      </div>
) : (
  <p>
    Please <Link to="/login">log in</Link> to rate this note.
  </p>
)}
      <p>
        {myRating
          ? `Your rating: ${myRating} out of 5`
          : "Select a star to rate this note."}
      </p>
    </div>
    

    {/* Comments Section */}
    <div className="comments-section">
      <h2>Comments and Feedback</h2>

      {currentUserId ? (
        <form onSubmit={handleAddComment}>
          <textarea
            value={commentText}
            onChange={(event) =>
              setCommentText(event.target.value)
            }
            placeholder="Share your thoughts about this note..."
            maxLength={1000}
            required
          />

          <p>
            {commentText.length}/1000 characters
          </p>

          <button
            type="submit"
            disabled={submittingComment}
          >
            {submittingComment
              ? "Submitting..."
              : "Post Comment"}
          </button>
        </form>
      ) : (
        <p>
          Please <Link to="/login">log in</Link> to
          comment and rate this note.
        </p>
      )}

      {/* Display Comments */}
      <div className="comments-list">
        <h3>Student Comments ({comments.length})</h3>

        {comments.length === 0 ? (
          <p>No comments yet. Be the first to comment!</p>
        ) : (
          comments.map((comment) => {
            const canDeleteComment =
              String(comment.commenterId) ===
                String(currentUserId) ||
              currentUserRole === "ADMIN";

            return (
              <div
                className="comment-card"
                key={comment.id}
              >
                <h4>{comment.commenterName}</h4>

                <p>{comment.content}</p>

                <small>
                  {new Date(
                    comment.createdAt
                  ).toLocaleString()}
                </small>

                {canDeleteComment && (
                  <button
                    type="button"
                    onClick={() =>
                      handleDeleteComment(comment.id)
                    }
                  >
                    Delete Comment
                  </button>
                )}
              </div>
            );
          })
        )}
      </div>
    </div>

  </div>
)}

</div>

      </main>
    </div>
  );
}

export default NoteDetails;
