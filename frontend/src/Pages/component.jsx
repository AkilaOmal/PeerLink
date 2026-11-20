
import { Link } from "react-router-dom";
import HeroImg from "../assets/HeroImg.png";
import "./Home.css";
import "./component.css";

function Component({
  id,
  catagory,
  module,
  topic,
  name,
  email,
  onDelete,
  canDelete,
  isSaved,
  onBookmark,
  averageRating = 0,
  totalRatings = 0
}) {
  return (
    <div className="card-wrapper">
      <Link to={`/notes/${id}`} className="card">
        <img
          className="card-img"
          src={HeroImg}
          alt="A learner building new skills on her laptop"
        />

        <div className="card-content">
  <p className="card-title">{catagory}</p>

  <h3>{module}</h3>

  <h2>{topic}</h2>

  {/* Uploader Information */}
  <div className="note-uploader-info">
    <p>
      <strong>Uploaded by:</strong> {name || "Unknown uploader"}
    </p>

    <p>
      <strong>Email:</strong> {email || "Email unavailable"}
    </p>
  </div>

  <div className="card-rating">
    <span>★ {Number(averageRating).toFixed(1)} / 5</span>
    <span>({totalRatings} ratings)</span>
  </div>
</div>
      </Link>

      <div className="note-card-actions">
        <button
          type="button"
          className="bookmark-note-button"
          onClick={(event) => {
            event.preventDefault();
            event.stopPropagation();
            onBookmark(id);
          }}
        >
          {isSaved ? "Remove Saved Note" : "Save Note"}
        </button>

        {canDelete && (
          <button
            type="button"
            className="delete-note-button"
            onClick={(event) => {
              event.preventDefault();
              event.stopPropagation();
              onDelete(id);
            }}
          >
            Delete Note
          </button>
        )}
      </div>
    </div>
  );
}

export default Component;
