
import { useEffect, useState } from 'react'
import axios from 'axios'
import Navbar from '../Components/Navbar'
import './NoteRequests.css'

const API_URL = 'http://localhost:8080/api/note-requests'

function NoteRequests() {
  const [openRequests, setOpenRequests] = useState([])
  const [myRequests, setMyRequests] = useState([])
  const [activeTab, setActiveTab] = useState('open')
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')

  const [formData, setFormData] = useState({
    title: '',
    subject: '',
    topic: '',
    academicYear: '',
    semester: '',
    description: '',
  })

  // Load open requests and the current user's requests
  const fetchRequests = async () => {
    try {
      setError('')

      const [openResponse, mineResponse] = await Promise.all([
        axios.get(API_URL, { withCredentials: true }),
        axios.get(`${API_URL}/mine`, { withCredentials: true }),
      ])

      setOpenRequests(openResponse.data)
      setMyRequests(mineResponse.data)
    } catch (err) {
      console.error('Error loading note requests:', err)
      setError(
        err.response?.data?.message ||
        'Unable to load note requests. Please try again.'
      )
    } finally {
      setLoading(false)
    }
  }

  // Automatically refresh when returning to the page
  useEffect(() => {
    fetchRequests()

    const handlePageFocus = () => {
      fetchRequests()
    }

    const handleVisibilityChange = () => {
      if (document.visibilityState === 'visible') {
        fetchRequests()
      }
    }

    window.addEventListener('focus', handlePageFocus)
    document.addEventListener('visibilitychange', handleVisibilityChange)

    return () => {
      window.removeEventListener('focus', handlePageFocus)
      document.removeEventListener(
        'visibilitychange',
        handleVisibilityChange
      )
    }
  }, [])

  // Update form fields
  const handleInputChange = (event) => {
    const { name, value } = event.target

    setFormData((previousData) => ({
      ...previousData,
      [name]: value,
    }))
  }

  // Submit a new note request
  const handleSubmit = async (event) => {
    event.preventDefault()

    try {
      setSubmitting(true)
      setError('')
      setSuccess('')

      await axios.post(API_URL, formData, {
        withCredentials: true,
      })

      setFormData({
        title: '',
        subject: '',
        topic: '',
        academicYear: '',
        semester: '',
        description: '',
      })

      setActiveTab('mine')
      await fetchRequests()

      setSuccess('Your note request was submitted successfully.')
    } catch (err) {
      console.error('Error creating note request:', err)
      setError(
        err.response?.data?.message ||
        'Unable to submit your request. Please check your details.'
      )
    } finally {
      setSubmitting(false)
    }
  }

  // Add or remove a reaction
  const handleReaction = async (request) => {
    try {
      setError('')

      if (request.hasReacted) {
        await axios.delete(`${API_URL}/${request.id}/reaction`, {
          withCredentials: true,
        })
      } else {
        await axios.post(
          `${API_URL}/${request.id}/reaction`,
          {},
          { withCredentials: true }
        )
      }

      await fetchRequests()
    } catch (err) {
      console.error('Error updating reaction:', err)
      setError(
        err.response?.data?.message ||
        'Unable to update your reaction.'
      )
    }
  }

  // Close one of the current user's requests
  const handleCloseRequest = async (requestId) => {
    const confirmed = window.confirm(
      'Are you sure you want to close this note request?'
    )

    if (!confirmed) return

    try {
      setError('')

      await axios.put(
        `${API_URL}/${requestId}/close`,
        {},
        { withCredentials: true }
      )

      setSuccess('Your note request has been closed.')
      await fetchRequests()
    } catch (err) {
      console.error('Error closing note request:', err)
      setError(
        err.response?.data?.message ||
        'Unable to close this request.'
      )
    }
  }

  // Check whether a request was created within the last 24 hours
  const isNewRequest = (createdAt) => {
    if (!createdAt) return false

    const requestTime = new Date(createdAt).getTime()
    const currentTime = Date.now()

    const hoursSinceCreated =
      (currentTime - requestTime) / (1000 * 60 * 60)

    return hoursSinceCreated <= 24 && hoursSinceCreated >= 0
  }

  // Display newest requests first
  const requestsToDisplay = (
    activeTab === 'open' ? openRequests : myRequests
  )
    .slice()
    .sort((a, b) => {
      return new Date(b.createdAt) - new Date(a.createdAt)
    })

  return (
    <>
      <Navbar />

      <main className="note-requests-page">
        <div className="note-requests-header">
          <h1>Note Requests</h1>
          <p>
            Request study materials or help other students by responding
            to their requests.
          </p>
        </div>

        {error && (
          <div className="request-message error-message">
            {error}
          </div>
        )}

        {success && (
          <div className="request-message success-message">
            {success}
          </div>
        )}

        {/* Create a new request */}
        <section className="create-request-section">
          <h2>Create a Note Request</h2>

          <form onSubmit={handleSubmit} className="note-request-form">
            <div className="request-form-grid">
              <div className="request-form-group">
                <label htmlFor="title">Request Title</label>
                <input
                  id="title"
                  type="text"
                  name="title"
                  value={formData.title}
                  onChange={handleInputChange}
                  placeholder="Example: Need Java OOP notes"
                  maxLength="255"
                  required
                />
              </div>

              <div className="request-form-group">
                <label htmlFor="subject">Subject</label>
                <input
                  id="subject"
                  type="text"
                  name="subject"
                  value={formData.subject}
                  onChange={handleInputChange}
                  placeholder="Example: Object Oriented Programming"
                  required
                />
              </div>

              <div className="request-form-group">
                <label htmlFor="topic">Topic</label>
                <input
                  id="topic"
                  type="text"
                  name="topic"
                  value={formData.topic}
                  onChange={handleInputChange}
                  placeholder="Example: Inheritance"
                  required
                />
              </div>

              <div className="request-form-group">
                <label htmlFor="academicYear">Academic Year</label>
                <input
                  id="academicYear"
                  type="text"
                  name="academicYear"
                  value={formData.academicYear}
                  onChange={handleInputChange}
                  placeholder="Example: 2"
                  required
                />
              </div>

              <div className="request-form-group">
                <label htmlFor="semester">Semester</label>
                <input
                  id="semester"
                  type="text"
                  name="semester"
                  value={formData.semester}
                  onChange={handleInputChange}
                  placeholder="Example: 1"
                  required
                />
              </div>
            </div>

            <div className="request-form-group">
              <label htmlFor="description">Description</label>
              <textarea
                id="description"
                name="description"
                value={formData.description}
                onChange={handleInputChange}
                placeholder="Describe the notes or study materials you need..."
                maxLength="1000"
                rows="4"
              />
            </div>

            <button
              type="submit"
              className="submit-request-button"
              disabled={submitting}
            >
              {submitting ? 'Submitting...' : 'Submit Request'}
            </button>
          </form>
        </section>

        {/* Request tabs */}
        <section className="requests-list-section">
          <div className="request-tabs">
            <button
              type="button"
              className={activeTab === 'open' ? 'active' : ''}
              onClick={() => setActiveTab('open')}
            >
              Open Requests ({openRequests.length})
            </button>

            <button
              type="button"
              className={activeTab === 'mine' ? 'active' : ''}
              onClick={() => setActiveTab('mine')}
            >
              My Requests ({myRequests.length})
            </button>
          </div>

          {loading ? (
            <p>Loading note requests...</p>
          ) : requestsToDisplay.length === 0 ? (
            <p className="no-requests-message">
              {activeTab === 'open'
                ? 'There are no open requests at the moment.'
                : 'You have not created any note requests yet.'}
            </p>
          ) : (
            <div className="note-request-list">
              {requestsToDisplay.map((request) => (
                <article className="note-request-card" key={request.id}>

                  {/* Request card heading */}
                  <div className="request-card-header">
                    <div className="request-title-wrapper">
                      <h3>{request.title}</h3>

                      {isNewRequest(request.createdAt) && (
                        <span className="new-request-badge">
                          NEW
                        </span>
                      )}
                    </div>

                    <span className="request-status">
                      {request.status}
                    </span>
                  </div>

                  {/* Academic information */}
                  <div className="request-academic-details">
                    <div className="request-detail-item">
                      <span>Subject</span>
                      <strong>{request.subject}</strong>
                    </div>

                    <div className="request-detail-item">
                      <span>Topic</span>
                      <strong>{request.topic}</strong>
                    </div>

                    <div className="request-detail-item">
                      <span>Academic Year</span>
                      <strong>{request.academicYear}</strong>
                    </div>

                    <div className="request-detail-item">
                      <span>Semester</span>
                      <strong>{request.semester}</strong>
                    </div>
                  </div>

                  {/* Request description */}
                  {request.description && (
                    <p className="request-description">
                      {request.description}
                    </p>
                  )}

                  {/* Requester information */}
                  <p className="requester-name">
                    Requested by: {request.requesterName}
                  </p>

                  {request.createdAt && (
                    <p className="request-date">
                      {new Date(request.createdAt).toLocaleString()}
                    </p>
                  )}

                  {/* Request actions */}
                  <div className="request-card-actions">
                    {activeTab === 'open' && (
                      <button
                        type="button"
                        onClick={() => handleReaction(request)}
                        className={`reaction-button ${
                          request.hasReacted ? 'reacted' : ''
                        }`}
                      >
                        <span className="reaction-label">
                          {request.hasReacted
                            ? '♥ Interested'
                            : '♡ I’m Interested'}
                        </span>

                        <span className="reaction-count">
                          {request.reactionCount}
                        </span>
                      </button>
                    )}

                    {activeTab === 'mine' &&
                      request.status === 'OPEN' && (
                        <button
                          type="button"
                          onClick={() => handleCloseRequest(request.id)}
                          className="close-request-button"
                        >
                          Close Request
                        </button>
                      )}
                  </div>
                </article>
              ))}
            </div>
          )}
        </section>
      </main>
    </>
  )
}

export default NoteRequests
