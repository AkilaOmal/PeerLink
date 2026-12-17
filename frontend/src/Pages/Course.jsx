import { useEffect, useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import axios from 'axios'
import Navbar from '../Components/Navbar'
import './Course.css'

function formatUploadDate(value) {
  const date = new Date(value)
  return Number.isNaN(date.getTime())
    ? 'Recently uploaded'
    : date.toLocaleDateString(undefined, { year: 'numeric', month: 'short', day: 'numeric' })
}

function getCoursePrice(video) {
  if (video.price === null || video.price === undefined || video.price === '') {
    return null
  }

  const price = Number(video.price)
  return Number.isFinite(price) && price >= 0 ? price : null
}

function isPaidCourse(video) {
  const price = getCoursePrice(video)
  return price !== null && price > 0
}

function formatCoursePrice(price) {
  return new Intl.NumberFormat('en-US', {
    style: 'currency',
    currency: 'USD',
  }).format(Number(price))
}

function Course() {
  const [videos, setVideos] = useState([])
  const [activeSubject, setActiveSubject] = useState('All subjects')
  const [isLoading, setIsLoading] = useState(true)
  const [errorMessage, setErrorMessage] = useState('')
  const [selectedVideo, setSelectedVideo] = useState(null)
  const [courseToPurchase, setCourseToPurchase] = useState(null)
  const [paymentNotice, setPaymentNotice] = useState('')
  const [paymentError, setPaymentError] = useState('')
  const [isSubmittingPayment, setIsSubmittingPayment] = useState(false)
  const [enrolledVideoIds, setEnrolledVideoIds] = useState(() => {
    try {
      const savedIds = JSON.parse(localStorage.getItem('peerlinkEnrolledVideos') || '[]')
      return new Set(savedIds.map(String))
    } catch {
      return new Set()
    }
  })
  const location = useLocation()
  const navigate = useNavigate()
  const isStudent = localStorage.getItem('peerlinkRole') === 'USER'
  const uploadNotice = location.state?.uploadComplete
    ? 'Your upload was added to the shared course catalog.'
    : ''

  function toggleEnrollment(videoId) {
    setEnrolledVideoIds((currentIds) => {
      const nextIds = new Set(currentIds)
      const normalizedId = String(videoId)
      if (nextIds.has(normalizedId)) {
        nextIds.delete(normalizedId)
      } else {
        nextIds.add(normalizedId)
      }
      localStorage.setItem('peerlinkEnrolledVideos', JSON.stringify([...nextIds]))
      window.dispatchEvent(new Event('peerlink-enrollment-change'))
      return nextIds
    })
  }

  function isEnrolled(videoId) {
    return enrolledVideoIds.has(String(videoId))
  }

  function requestEnrollment(video) {
    if (isEnrolled(video.id)) {
      toggleEnrollment(video.id)
    } else if (getCoursePrice(video) === null) {
      return
    } else if (isPaidCourse(video)) {
      setPaymentNotice('')
      setPaymentError('')
      setCourseToPurchase(video)
    } else {
      toggleEnrollment(video.id)
    }
  }

  async function completeDemoPayment() {
    if (!courseToPurchase) return

    const purchasedCourse = courseToPurchase
    setIsSubmittingPayment(true)
    setPaymentError('')

    try {
      await axios.post(
        'http://localhost:8080/api/payments',
        { videoId: purchasedCourse.id },
        { withCredentials: true }
      )

      setEnrolledVideoIds((currentIds) => {
        const nextIds = new Set(currentIds)
        nextIds.add(String(purchasedCourse.id))
        localStorage.setItem('peerlinkEnrolledVideos', JSON.stringify([...nextIds]))
        window.dispatchEvent(new Event('peerlink-enrollment-change'))
        return nextIds
      })
      setPaymentNotice(`Demo payment complete. You are enrolled in ${purchasedCourse.subject}.`)
      setCourseToPurchase(null)
    } catch (error) {
      setPaymentError(
        error.response?.data?.message ||
        'Could not save your demo purchase. Please try again.'
      )
    } finally {
      setIsSubmittingPayment(false)
    }
  }

  useEffect(() => {
    let isCurrent = true

    async function loadVideos() {
      setIsLoading(true)
      setErrorMessage('')

      try {
        const response = await axios.get('http://localhost:8080/api/videos', {
          withCredentials: true,
        })
        if (isCurrent) {
          setVideos(response.data)
        }
      } catch (error) {
        if (isCurrent && error.response?.status === 401) {
          navigate('/login', { replace: true })
        } else if (isCurrent) {
          setErrorMessage('Could not load courses. Please try again.')
        }
      } finally {
        if (isCurrent) {
          setIsLoading(false)
        }
      }
    }

    loadVideos()
    return () => {
      isCurrent = false
    }
  }, [navigate])

  const subjects = ['All subjects', ...new Set(videos.map((video) => video.subject))]
  const filteredVideos = activeSubject === 'All subjects'
    ? videos
    : videos.filter((video) => video.subject === activeSubject)

  return (
    <div className="course-catalog-page">
      <Navbar />

      <main className="course-catalog-main">
        <header className="course-catalog-heading">
          <div>
            <p className="course-catalog-eyebrow">PEERLINK LIBRARY</p>
            <h1>Uploaded Courses</h1>
            <p>Explore videos shared by the PeerLink community.</p>
          </div>
          <Link className="course-upload-link" to="/user">
            Upload a video
          </Link>
        </header>

        {uploadNotice && (
          <p className="course-catalog-notice" role="status">
            {uploadNotice}
          </p>
        )}
        {paymentNotice && (
          <p className="course-catalog-notice" role="status">
            {paymentNotice}
          </p>
        )}

        {!isLoading && videos.length > 0 && (
          <nav className="course-subject-filters" aria-label="Filter courses by subject">
            {subjects.map((subject) => (
              <button
                key={subject}
                type="button"
                className={activeSubject === subject ? 'active' : ''}
                aria-pressed={activeSubject === subject}
                onClick={() => setActiveSubject(subject)}
              >
                {subject}
              </button>
            ))}
          </nav>
        )}

        {isLoading && <p className="course-catalog-message">Loading courses...</p>}
        {errorMessage && (
          <p className="course-catalog-message error" role="alert">
            {errorMessage}
          </p>
        )}
        {!isLoading && !errorMessage && videos.length === 0 && (
          <div className="course-catalog-empty">
            <h2>No courses uploaded yet</h2>
            <p>Be the first to share a video with the PeerLink community.</p>
            <Link to="/user">Upload a video</Link>
          </div>
        )}
        {!isLoading && !errorMessage && filteredVideos.length === 0 && videos.length > 0 && (
          <p className="course-catalog-message">There are no courses in this subject yet.</p>
        )}

        <section className="course-card-grid" aria-label="Uploaded courses">
          {filteredVideos.map((video, index) => (
            <div className="course-card-shell" key={video.id}>
              <button
                className="course-catalog-card"
                type="button"
                onClick={() => setSelectedVideo(video)}
                aria-label={`View ${video.subject}: ${video.originalFileName || video.description}`}
              >
                <span className={`course-card-media tone-${index % 4}`} aria-hidden="true">
                  <span className="course-play-icon">▶</span>
                  <span>{video.source === 'file' ? 'Uploaded video' : 'Video link'}</span>
                </span>

                <span className="course-card-content">
                  <span className="course-card-subject">{video.subject}</span>
                  <span className={`course-card-price ${
                    getCoursePrice(video) === null
                      ? 'unavailable'
                      : isPaidCourse(video)
                        ? 'paid'
                        : 'free'
                  }`}>
                    {getCoursePrice(video) === null
                      ? 'Price unavailable'
                      : isPaidCourse(video)
                        ? formatCoursePrice(video.price)
                        : 'Free'}
                  </span>
                  <span className="course-card-title">{video.originalFileName || video.subject}</span>
                  <span className="course-card-description">{video.description}</span>
                  <span className="course-card-meta">
                    <span>{video.source === 'file' ? 'Video' : 'External link'}</span>
                    <time dateTime={video.uploadedAt}>{formatUploadDate(video.uploadedAt)}</time>
                  </span>
                </span>
              </button>
              {isStudent && (
                <button
                  className={`course-card-enroll ${isEnrolled(video.id) ? 'enrolled' : ''}`}
                  type="button"
                  onClick={() => requestEnrollment(video)}
                  aria-pressed={isEnrolled(video.id)}
                  disabled={getCoursePrice(video) === null}
                >
                  {getCoursePrice(video) === null
                    ? 'Price unavailable'
                    : isEnrolled(video.id)
                      ? 'Enrolled'
                    : isPaidCourse(video)
                      ? `Buy & enroll ${formatCoursePrice(video.price)}`
                      : 'Enroll'}
                </button>
              )}
            </div>
          ))}
        </section>
      </main>

      {selectedVideo && (
        <div className="course-detail-backdrop" onClick={() => setSelectedVideo(null)}>
          <section
            className="course-detail-dialog"
            role="dialog"
            aria-modal="true"
            aria-labelledby="course-detail-title"
            onClick={(event) => event.stopPropagation()}
          >
            <header className="course-detail-header">
              <div>
                <span className="course-card-subject">{selectedVideo.subject}</span>
                <h2 id="course-detail-title">
                  {selectedVideo.originalFileName || selectedVideo.subject}
                </h2>
              </div>
              <button
                type="button"
                className="course-detail-close"
                aria-label="Close course details"
                onClick={() => setSelectedVideo(null)}
              >
                ×
              </button>
            </header>

            {isStudent && getCoursePrice(selectedVideo) === null ? (
              <div className="course-detail-paywall">
                <p>Pricing information is unavailable. You can’t enroll until the course price can be verified.</p>
              </div>
            ) : isStudent && isPaidCourse(selectedVideo) && !isEnrolled(selectedVideo.id) ? (
              <div className="course-detail-paywall">
                <p>
                  This is a paid course ({formatCoursePrice(selectedVideo.price)}).
                  Complete the demo card checkout to enroll and access the lesson.
                </p>
                <button
                  type="button"
                  onClick={() => {
                    setCourseToPurchase(selectedVideo)
                    setSelectedVideo(null)
                  }}
                >
                  Continue to demo checkout
                </button>
              </div>
            ) : selectedVideo.source === 'file' ? (
              <video
                className="course-detail-player"
                controls
                autoPlay
                preload="metadata"
                crossOrigin="use-credentials"
                src={`http://localhost:8080/api/videos/${selectedVideo.id}/file`}
                aria-label={`Play ${selectedVideo.subject} video`}
              />
            ) : (
              <div className="course-detail-link">
                <p>This course was submitted as an external video link.</p>
                <a href={selectedVideo.videoLink} target="_blank" rel="noreferrer">
                  Open video
                </a>
              </div>
            )}

            <div className="course-detail-information">
              <h3>About this video</h3>
              <p>{selectedVideo.description}</p>
              <p className={`course-card-price ${
                getCoursePrice(selectedVideo) === null
                  ? 'unavailable'
                  : isPaidCourse(selectedVideo)
                    ? 'paid'
                    : 'free'
              }`}>
                {getCoursePrice(selectedVideo) === null
                  ? 'Price unavailable'
                  : isPaidCourse(selectedVideo)
                    ? `Price: ${formatCoursePrice(selectedVideo.price)}`
                    : 'Free course'}
              </p>
              <div>
                <span>{selectedVideo.source === 'file' ? 'Uploaded video' : 'External video link'}</span>
                <time dateTime={selectedVideo.uploadedAt}>
                  Uploaded {formatUploadDate(selectedVideo.uploadedAt)}
                </time>
              </div>
            </div>
          </section>
        </div>
      )}

      {courseToPurchase && (
        <div className="course-checkout-backdrop">
          <section
            className="course-checkout-dialog"
            role="dialog"
            aria-modal="true"
            aria-labelledby="course-checkout-title"
          >
            <header className="course-detail-header">
              <div>
                <span className="course-card-subject">DEMO CHECKOUT</span>
                <h2 id="course-checkout-title">Complete enrollment</h2>
              </div>
              <button
                type="button"
                className="course-detail-close"
                aria-label="Close checkout"
                onClick={() => setCourseToPurchase(null)}
              >
                ×
              </button>
            </header>

            <p className="course-checkout-course">
              {courseToPurchase.originalFileName || courseToPurchase.subject}
            </p>
            <p className="course-checkout-notice">
              Demo only: this records a simulated purchase. No real payment is processed.
            </p>
            {paymentError && (
              <p className="course-checkout-notice" role="alert">
                {paymentError}
              </p>
            )}
            <div className="course-checkout-card" aria-label="Demo card payment method">
              <span>Card payment</span>
              <strong>Visa ···· 4242</strong>
            </div>
            <p className="course-checkout-total">
              Total <strong>{formatCoursePrice(courseToPurchase.price)}</strong>
            </p>
            <div className="course-checkout-actions">
              <button
                type="button"
                className="secondary"
                disabled={isSubmittingPayment}
                onClick={() => setCourseToPurchase(null)}
              >
                Cancel
              </button>
              <button
                type="button"
                disabled={isSubmittingPayment}
                onClick={completeDemoPayment}
              >
                {isSubmittingPayment ? 'Saving purchase...' : 'Pay and enroll'}
              </button>
            </div>
          </section>
        </div>
      )}
    </div>
  )
}

export default Course