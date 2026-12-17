
import { useState } from "react";
import "./UploadNote.css";

function UploadNote({ onClose, onUploadSuccess }) {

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

  const [selectedFile, setSelectedFile] = useState(null);
  const [fileError, setFileError] = useState("");

  // Handle text inputs and dropdowns
  const handleChange = (e) => {
    setFormData({
      ...formData,
      [e.target.name]: e.target.value
    });
  };

  // Handle file selection
  const handleFileChange = (e) => {
    const file = e.target.files[0];

    // Clear the previous error
    setFileError("");

    // Check whether a file was selected
    if (!file) {
      setSelectedFile(null);
      return;
    }

    // Supported file extensions
    const allowedExtensions = [
      "pdf", "doc", "docx", "ppt", "pptx"
    ];

    const fileExtension = file.name
      .split(".")
      .pop()
      .toLowerCase();

    // Check file format
    if (!allowedExtensions.includes(fileExtension)) {
      setFileError(
        "Please select a PDF, DOC, DOCX, PPT or PPTX file."
      );
      setSelectedFile(null);
      e.target.value = "";
      return;
    }

    // Maximum file size: 10 MB
    const maxSize = 10 * 1024 * 1024;

    if (file.size > maxSize) {
      setFileError("File size must be less than 10 MB.");
      setSelectedFile(null);
      e.target.value = "";
      return;
    }

    // File is valid
    setSelectedFile(file);
  };

  // Handle form submission
  const handleSubmit = async (e) => {
    e.preventDefault();

    if (!selectedFile) {
      alert("Please select a file.");
      return;
    }

    const data = new FormData();

    // Add note details
    Object.entries(formData).forEach(([key, value]) => {
      data.append(key, value);
    });

    // Add actual document
    data.append("file", selectedFile);

    try {
      const response = await fetch(
        "http://localhost:8080/api/notes",
        {
          method: "POST",
          body: data,
          credentials: "include"
        }
      );

      // Handle backend errors
      if (!response.ok) {

        const responseText = await response.text();

        let errorMessage = "File upload failed.";

        // Try to read the backend JSON response
        try {
          const errorData = JSON.parse(responseText);

          errorMessage =
            errorData.message || errorMessage;

        } catch {
          // Handle plain-text backend error responses
          if (responseText) {
            errorMessage = responseText;
          }
        }

        throw new Error(errorMessage);
      }

      // Read successful response only once
      const savedNote = await response.json();

      alert("Note and document uploaded successfully!");

      if (onUploadSuccess) {
        onUploadSuccess(savedNote);
      }

      if (onClose) {
        onClose();
      }

      console.log("Saved note:", savedNote);

      // Reset form after successful upload
      setFormData({
        title: "",
        subject: "",
        topic: "",
        academicYear: "",
        semester: "",
        noteType: "",
        description: "",
        visibility: "PUBLIC"
      });

      setSelectedFile(null);
      setFileError("");

    } catch (error) {
      console.error("Upload error:", error);

      alert("Upload failed: " + error.message);
    }
  };

  return (
    <div className="upload-note-page">

      <h1>Upload Study Notes</h1>
      <p>Share your knowledge with other students.</p>

      <form onSubmit={handleSubmit}>

        <label>Note Category</label>

        <select
          name="title"
          value={formData.title}
          onChange={handleChange}
          required
        >
          <option value="">Select Note Category</option>
          <option value="Computer Science">Computer Science</option>
          <option value="Software Engineering">Software Engineering</option>
          <option value="Data Science">Data Science</option>
          <option value="Information Technology">Information Technology</option>
          <option value="Database Systems">Database Systems</option>
          <option value="Networking">Networking</option>
          <option value="Mathematics">Mathematics</option>
          <option value="Business and Management">Business and Management</option>
          <option value="Other">Other</option>
        </select>

        <label>Module</label>

        <input
          type="text"
          name="subject"
          value={formData.subject}
          onChange={handleChange}
          placeholder="Enter subject"
          required
        />

        <label>Topic</label>

        <input
          type="text"
          name="topic"
          value={formData.topic}
          onChange={handleChange}
          placeholder="Enter module or topic"
          required
        />

        <label>Academic Year</label>

        <select
          name="academicYear"
          value={formData.academicYear}
          onChange={handleChange}
          required
        >
          <option value="">Select year</option>
          <option value="1">Year 1</option>
          <option value="2">Year 2</option>
          <option value="3">Year 3</option>
          <option value="4">Year 4</option>
        </select>

        <label>Semester</label>

        <select
          name="semester"
          value={formData.semester}
          onChange={handleChange}
          required
        >
          <option value="">Select semester</option>
          <option value="1">Semester 1</option>
          <option value="2">Semester 2</option>
        </select>

        <label>Note Type</label>

        <select
          name="noteType"
          value={formData.noteType}
          onChange={handleChange}
          required
        >
          <option value="">Select note type</option>
          <option value="LECTURE_NOTES">Lecture Notes</option>
          <option value="TUTORIAL">Tutorial</option>
          <option value="PAST_PAPER">Past Paper</option>
          <option value="ASSIGNMENT">Assignment</option>
          <option value="REVISION">Revision Notes</option>
          <option value="OTHER">Other</option>
        </select>

        <label>Description</label>

        <textarea
          name="description"
          value={formData.description}
          onChange={handleChange}
          placeholder="Describe your notes..."
          rows="4"
        />

        <label>Upload File</label>

        <input
          type="file"
          accept=".pdf,.doc,.docx,.ppt,.pptx"
          onChange={handleFileChange}
          required
        />

        {fileError && (
          <p className="file-error">{fileError}</p>
        )}

        {selectedFile && (
          <div className="file-preview">
            <p>
              <strong>Selected file:</strong>{" "}
              {selectedFile.name}
            </p>

            <p>
              <strong>File size:</strong>{" "}
              {(selectedFile.size / (1024 * 1024)).toFixed(2)} MB
            </p>
          </div>
        )}

        <label>Visibility</label>

        <select
          name="visibility"
          value={formData.visibility}
          onChange={handleChange}
        >
          <option value="PUBLIC">Public</option>
          <option value="PRIVATE">Private</option>
        </select>

        <button type="submit">
          Upload Notes
        </button>

      </form>

    </div>
  );
}

export default UploadNote;
