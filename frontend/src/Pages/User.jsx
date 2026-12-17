
import { useState, useEffect } from 'react'
import { useNavigate } from 'react-router-dom'
import Navbar from '../Components/Navbar'
import axios from 'axios'
import './Home.css'
import './User.css'
import UploadNote from './UploadNote'

const maxVideoSize = 100 * 1024 * 1024

const videoSubjects = [
  'Computer Science',
  'Software Engineering',
  'Information Systems',
  'Object-Oriented Programming (OOP)',
  'Data Structures and Algorithms',
  'Database Systems',
  'Computer Networks',
  'Web Development',
  'Other',
]

const sidebarItems = [
  { label: 'Profile', icon: 'profile' },
  { label: 'Enrolled Courses', icon: 'course' },
  { label: 'Uploaded Notes', icon: 'notes' },
  { label: 'Note Requests', icon: 'notes' },
  { label: 'Payments', icon: 'payments' },
  { label: 'Logout', icon: 'logout' },
]

const notificationItems = [
  { label: 'Video Upload Review', meta: '1 day ago' },
  { label: 'New Assignment Request', meta: '1 day ago' },
  { label: 'New Message', meta: '1 day ago' },
  { label: 'Note Requested', meta: '3 days ago' },
  { label: 'Payment Update', meta: '5 days ago' },
]

function formatLessonDate(value) {
  const date = new Date(value)

  return Number.isNaN(date.getTime())
    ? 'Recently uploaded'
    : date.toLocaleDateString(undefined, {
        year: 'numeric',
        month: 'short',
        day: 'numeric',
      })
}

function formatPaymentDate(value) {
  const date = new Date(value)
  return Number.isNaN(date.getTime())
    ? 'Date unavailable'
    : date.toLocaleString(undefined, {
        year: 'numeric',
        month: 'short',
        day: 'numeric',
        hour: 'numeric',
        minute: '2-digit',
      })
}

function formatPaymentAmount(amount) {
  return new Intl.NumberFormat('en-US', {
    style: 'currency',
    currency: 'USD',
  }).format(Number(amount))
}

function UserIcon({ name }) {
  const navigate = useNavigate()
  const common = {
    width: 20,
    height: 20,
    viewBox: '0 0 24 24',
    fill: 'none',
    stroke: 'currentColor',
    strokeWidth: 1.7,
    strokeLinecap: 'round',
    strokeLinejoin: 'round',
    'aria-hidden': true,
  }

  const icons = {
    profile: (
      <>
        <circle cx="12" cy="7.5" r="3.5" />
        <path d="M5 19.5v-1.6A7 7 0 0 1 19 18v1.5" />
      </>
    ),
    course: (
      <>
        <path d="M3 7.8 12 4l9 3.8-9 3.8L3 7.8Z" />
        <path d="M7 9.8v4.8c2.4 1.8 6.6 1.8 9 0V9.8" />
        <path d="M21 8v7" />
      </>
    ),
    notes: (
      <>
        <path d="M8 3.5h7l4 4v12.5a1.5 1.5 0 0 1-1.5 1.5h-9A1.5 1.5 0 0 1 7 20.1V5a1.5 1.5 0 0 1 1.5-1.5Z" />
        <path d="M15 3.5v4h4" />
        <path d="M9 12h6M9 15h6" />
      </>
    ),
    payments: (
      <>
        <rect x="3" y="5" width="18" height="14" rx="2" />
        <path d="M3 10h18M7 15h5" />
      </>
    ),
    logout: (
      <>
        <path d="M10 4H5.5A1.5 1.5 0 0 0 4 5.5v13A1.5 1.5 0 0 0 5.5 20H10" />
        <path d="M14 8l5 4-5 4" />
        <path d="M8 12h11" />
      </>
    ),
    search: (
      <>
        <circle cx="10.5" cy="10.5" r="6.5" />
        <path d="m16 16 4.5 4.5" />
      </>
    ),
    cart: (
      <>
        <circle cx="9" cy="18" r="1.3" />
        <circle cx="17" cy="18" r="1.3" />
        <path d="M3 4h2l2.3 10.4h8.9l2.2-7.8H6.1" />
      </>
    ),
    bell: (
      <>
        <path d="M18 9a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9Z" />
        <path d="M10 21a2 2 0 0 0 4 0" />
      </>
    ),
    upload: (
      <>
        <path d="M8 15.5v2.5h8v-2.5" />
        <path d="M12 4v9" />
        <path d="m8.8 7.5 3.2-3.2 3.2 3.2" />
      </>
    ),
    download: (
      <>
        <path d="M12 4v9" />
        <path d="m8.5 19.5 3.5 3.5 3.5-3.5" />
        <path d="M4 18.5h16" />
      </>
    ),
    notification: (
      <>
        <path d="M8 18.5h8" />
        <path d="M10 18.5V9.8A2 2 0 0 1 12 8a2 2 0 0 1 2 1.8v8.7" />
        <path d="M7.5 9.5a4.5 4.5 0 0 1 9 0" />
      </>
    ),
  }

  return <svg {...common}>{icons[name]}</svg>
}

function User() {
  const navigate = useNavigate()

  const [activeSection, setActiveSection] = useState('Profile')
  const [isNoteUploadOpen, setIsNoteUploadOpen] = useState(false)
const [uploadedNotes, setUploadedNotes] = useState([])
const [isLoadingNotes, setIsLoadingNotes] = useState(true)
const [notesError, setNotesError] = useState('')

  // Profile state
  const [userProfile, setUserProfile] = useState(null)
  const [profileError, setProfileError] = useState('')

  // Enrolled courses state
  const [enrolledCourses, setEnrolledCourses] = useState([])
  const [enrolledCoursesError, setEnrolledCoursesError] = useState('')
  const [isLoadingEnrolledCourses, setIsLoadingEnrolledCourses] = useState(true)
  const [coursePayments, setCoursePayments] = useState([])
  const [isLoadingPayments, setIsLoadingPayments] = useState(true)
  const [paymentsError, setPaymentsError] = useState('')

  // Uploaded lessons state
  const [uploadedLessons, setUploadedLessons] = useState([])
  const [isLoadingLessons, setIsLoadingLessons] = useState(true)
  const [lessonsError, setLessonsError] = useState('')
  const [deletingLessonId, setDeletingLessonId] = useState(null)

  // Video upload state
  const [isUploadOpen, setIsUploadOpen] = useState(false)
  const [isUploading, setIsUploading] = useState(false)
  const [videoSource, setVideoSource] = useState('file')
  const [videoPricing, setVideoPricing] = useState('free')
  const [videoFile, setVideoFile] = useState(null)
  const [uploadError, setUploadError] = useState('')
  const [uploadStatus, setUploadStatus] = useState('')

  // Dashboard section navigation
  const navigateToSection = (sectionLabel) => {
    const sectionIds = {
      Profile: 'profile',
      'Enrolled Courses': 'enrolled-courses',
      'Uploaded Notes': 'uploaded-notes',
      Payments: 'payments',
    }

    const sectionId = sectionIds[sectionLabel]

    if (!sectionId) return

    setActiveSection(sectionLabel)

    // Wait until the browser has updated the active section state.
    requestAnimationFrame(() => {
      const section = document.getElementById(sectionId)

      if (section) {
        section.scrollIntoView({
          behavior: 'smooth',
          block: 'start',
        })
      }
    })
  }

  // Load profile and uploaded lessons
  useEffect(() => {
    async function loadEnrolledCourses() {
      try {
        const savedIds = JSON.parse(
          localStorage.getItem('peerlinkEnrolledVideos') || '[]'
        )
        if (!Array.isArray(savedIds)) {
          throw new Error('Saved course enrollments are invalid.')
        }

        const enrolledIds = new Set(savedIds.map(String))
        if (enrolledIds.size === 0) {
          setEnrolledCourses([])
          setEnrolledCoursesError('')
          return
        }

        const response = await axios.get('http://localhost:8080/api/videos', {
          withCredentials: true,
        })
        setEnrolledCourses(
          response.data.filter((video) => enrolledIds.has(String(video.id)))
        )
        setEnrolledCoursesError('')
      } catch (error) {
        console.error('Enrolled courses loading error:', error)
        setEnrolledCoursesError(
          error.response?.data?.message ||
          'Unable to load your enrolled courses.'
        )
      } finally {
        setIsLoadingEnrolledCourses(false)
      }
    }

    loadEnrolledCourses()

    const userId = localStorage.getItem('peerlinkUserId')
    axios.get('http://localhost:8080/api/payments/mine', {
      withCredentials: true,
    })
      .then((response) => {
        setCoursePayments(response.data)
        setPaymentsError('')
      })
      .catch((error) => {
        console.error('Course payments loading error:', error)
        setPaymentsError(
          error.response?.data?.message ||
          'Unable to load your course payments.'
        )
      })
      .finally(() => {
        setIsLoadingPayments(false)
      })

    if (!userId) {
      setProfileError('User ID not found. Please log in again.')
    } else {// Load notes uploaded by the logged-in user
axios.get('http://localhost:8080/api/notes/mine', {
  withCredentials: true,
})
  .then((response) => {
    setUploadedNotes(response.data)
    setNotesError('')
  })
  .catch((error) => {
    console.error('Notes loading error:', error)

    setNotesError(
      error.response?.data?.message ||
      'Unable to load your uploaded notes.'
    )
  })
  .finally(() => {
    setIsLoadingNotes(false)
  })
      axios.get(`http://localhost:8080/api/user/${userId}`, {
        withCredentials: true,
      })
        .then((response) => {
          setUserProfile(response.data)
        })
        .catch((error) => {
          console.error('Profile loading error:', error)
          setProfileError('Unable to load your profile.')
        })
    }

    axios.get('http://localhost:8080/api/videos/mine', {
      withCredentials: true,
    })
      .then((response) => {
        setUploadedLessons(response.data)
        setLessonsError('')
      })
      .catch((error) => {
        console.error('Lessons loading error:', error)

        setLessonsError(
          error.response?.data?.message ||
          'Unable to load your uploaded lessons.'
        )
      })
      .finally(() => {
        setIsLoadingLessons(false)
      })
  }, [])

  // Change between file and link upload
  const onVideoSourceChange = (event) => {
    setVideoSource(event.target.value)
    setVideoFile(null)
    setUploadError('')
    setUploadStatus('')
  }

  // Validate selected video file
  const onVideoFileChange = (event) => {
    const selectedFile = event.target.files?.[0]

    setUploadError('')
    setUploadStatus('')

    if (!selectedFile) {
      setVideoFile(null)
      return
    }

    if (selectedFile.size > maxVideoSize) {
      setVideoFile(null)
      event.target.value = ''
      setUploadError('The selected video exceeds the 100 MB limit.')
      return
    }

    if (!selectedFile.type.startsWith('video/')) {
      setVideoFile(null)
      event.target.value = ''
      setUploadError('Please select a valid video file.')
      return
    }

    setVideoFile(selectedFile)
  }

  // Upload video
  const onVideoSubmit = async (event) => {
    event.preventDefault()

    setUploadError('')
    setUploadStatus('')

    const formElement = event.currentTarget
    const formData = new FormData(formElement)
    formData.set('pricingType', videoPricing)
    if (videoPricing === 'free') {
      formData.delete('price')
    }

    if (videoSource === 'file') {
      if (!videoFile) {
        setUploadError('Please select a video file.')
        return
      }

      if (videoFile.size > maxVideoSize) {
        setUploadError('The selected video exceeds the 100 MB limit.')
        return
      }

      formData.set('video', videoFile)
      formData.delete('videoLink')
    } else {
      formData.delete('video')
    }

    setIsUploading(true)

    try {
      await axios.post(
        'http://localhost:8080/api/videos',
        formData,
        {
          withCredentials: true,
        }
      )

      const response = await axios.get(
        'http://localhost:8080/api/videos/mine',
        {
          withCredentials: true,
        }
      )

      setUploadedLessons(response.data)
      setLessonsError('')
      setUploadStatus('Your video was uploaded successfully!')

      formElement.reset()
      setVideoSource('file')
      setVideoPricing('free')
      setVideoFile(null)
    } catch (error) {
      console.error('Video upload error:', error)

      setUploadError(
        error.response?.data?.message ||
        'Unable to upload your video. Please try again.'
      )
    } finally {
      setIsUploading(false)
    }
  }

  // Delete an uploaded lesson
  const onDeleteLesson = async (lesson) => {
    const confirmed = window.confirm(
      `Are you sure you want to delete "${lesson.originalFileName || lesson.subject}"?`
    )

    if (!confirmed) return

    setDeletingLessonId(lesson.id)
    setLessonsError('')

    try {
      await axios.delete(
        `http://localhost:8080/api/videos/${lesson.id}`,
        {
          withCredentials: true,
        }
      )

      setUploadedLessons((previousLessons) =>
        previousLessons.filter((item) => item.id !== lesson.id)
      )
    } catch (error) {
      console.error('Video deletion error:', error)

      setLessonsError(
        error.response?.data?.message ||
        'Unable to delete this lesson. Please try again.'
      )
    } finally {
      setDeletingLessonId(null)
    }
  }

  // Remove a course from the displayed list
  const removeEnrolledCourse = (courseId) => {
    const remainingCourses = enrolledCourses.filter(
      (course) => String(course.id) !== String(courseId)
    )
    setEnrolledCourses(remainingCourses)
    localStorage.setItem(
      'peerlinkEnrolledVideos',
      JSON.stringify(remainingCourses.map((course) => course.id))
    )
    window.dispatchEvent(new Event('peerlink-enrollment-change'))
  }
  const currentUserId = Number(localStorage.getItem('peerlinkUserId'))
  const ownerPayments = coursePayments.filter(
    (payment) => payment.ownerId === currentUserId
  )
  const totalCourseIncome = ownerPayments.reduce(
    (total, payment) => total + Number(payment.amount),
    0
  )

  return (
    <div className="peerlink-user-page">
      <Navbar />

      <main className="peerlink-user-main">
        <h1 className="peerlink-page-title">User Dashboard</h1>

        <div className="peerlink-content-grid">
          <aside className="peerlink-sidebar">
            <nav className="peerlink-sidebar-nav">
              {sidebarItems.map((item) => (
                <button
                  key={item.label}
                  type="button"
                  onClick={() => {
  if (item.label === 'Note Requests') {
    navigate('/note-requests')
    return
  }

  if (item.label === 'Logout') {
                      document.querySelector('.home-register-link')?.click()
                      return
                    }

                    navigateToSection(item.label)
                  }}
                  className={`peerlink-sidebar-item${
                    activeSection === item.label ? ' active' : ''
                  }`}
                >
                  <span className="peerlink-sidebar-icon">
                    <UserIcon name={item.icon} />
                  </span>
                  <span>{item.label}</span>
                </button>
              ))}
            </nav>

            <div className="peerlink-notification-box">
              <div className="peerlink-box-header">
                <span className="peerlink-bell-mini">
                  <UserIcon name="notification" />
                </span>
                <span>Notifications</span>
                <button type="button" className="peerlink-view-all">
                  View All
                </button>
              </div>

              {notificationItems.map((item) => (
                <div key={item.label} className="peerlink-notification-row">
                  <span className="peerlink-notification-dot" aria-hidden="true" />
                  <div className="peerlink-notification-copy">
                    <p>{item.label}</p>
                    <small>{item.meta}</small>
                  </div>
                </div>
              ))}
            </div>

            <div className="peerlink-upload-box">
              <div className="peerlink-upload-icon">
                <UserIcon name="upload" />
              </div>

              <p>Upload your KUPPI video here</p>

              <button
                type="button"
                onClick={() => {
                  setUploadError('')
                  setUploadStatus('')
                  setVideoSource('file')
                  setVideoPricing('free')
                  setVideoFile(null)
                  setIsUploadOpen(true)
                }}
              >
                Upload Video
              </button>
            </div>
          </aside>

          <section
            id="profile"
            className="peerlink-panel profile-panel"
          >
            <div className="peerlink-profile-header">
              <div className="peerlink-profile-avatar">
                <UserIcon name="profile" />
              </div>

              <div className="peerlink-profile-copy">
                <h2>
                  {userProfile?.firstName ||
                    (profileError ? 'Profile unavailable' : 'Loading profile...')}
                </h2>

                <p>
                  {userProfile?.email ||
                    (profileError && 'Could not load your profile.')}
                </p>
              </div>
            </div>

            <div className="peerlink-stat-grid">
              <div>
                <strong>109</strong>
                <span>Stats</span>
              </div>

              <div>
                <strong>55</strong>
                <span>Followers</span>
              </div>

              <div>
                <strong>{enrolledCourses.length}</strong>
                <span>Course</span>
              </div>
            </div>
          </section>

          <section
            id="enrolled-courses"
            className="peerlink-panel course-panel"
          >
            <h2>Enrolled Courses</h2>

            {enrolledCoursesError ? (
              <p className="uploaded-lessons-error" role="alert">
                {enrolledCoursesError}
              </p>
            ) : isLoadingEnrolledCourses ? (
              <p className="uploaded-lessons-empty">
                Loading your courses...
              </p>
            ) : enrolledCourses.length === 0 ? (
              <p className="uploaded-lessons-empty">
                You have not enrolled in any courses yet.
              </p>
            ) : (
              <div className="peerlink-course-grid">
                {enrolledCourses.map((course) => (
                  <div className="peerlink-course-item" key={course.id}>
                    <span className="peerlink-course-subject">
                      {course.subject}
                    </span>

                    <div className="peerlink-course-title">
                      {course.originalFileName || course.subject}
                    </div>

                    <p className="peerlink-enrolled-description">
                      {course.description}
                    </p>

                    <button
                      type="button"
                      className="peerlink-remove-course"
                      onClick={() => removeEnrolledCourse(course.id)}
                    >
                      Remove Course
                    </button>
                  </div>
                ))}
              </div>
            )}
          </section>

          <section className="peerlink-panel uploaded-lessons-panel">
            <div className="uploaded-lessons-heading">
              <h2>Uploaded Lessons</h2>
              {!isLoadingLessons && (
                <span>{uploadedLessons.length}</span>
              )}
            </div>

            {lessonsError && (
              <p className="uploaded-lessons-error" role="alert">
                {lessonsError}
              </p>
            )}

            {isLoadingLessons ? (
              <p className="uploaded-lessons-empty">
                Loading your lessons...
              </p>
            ) : uploadedLessons.length === 0 ? (
              <p className="uploaded-lessons-empty">
                You have not uploaded any lessons yet.
              </p>
            ) : (
              <div className="uploaded-lessons-list">
                {uploadedLessons.map((lesson) => (
                  <article
                    className="uploaded-lesson-row"
                    key={lesson.id}
                  >
                    <div className="uploaded-lesson-info">
                      <span className="uploaded-lesson-subject">
                        {lesson.subject}
                      </span>

                      <h3>
                        {lesson.originalFileName || lesson.subject}
                      </h3>

                      <p>{lesson.description}</p>

                      <small>
                        {lesson.source === 'file'
                          ? 'Video file'
                          : 'Video link'}
                        {' · '}
                        {formatLessonDate(lesson.uploadedAt)}
                      </small>
                    </div>

                    <button
                      type="button"
                      className="uploaded-lesson-delete"
                      disabled={deletingLessonId !== null}
                      onClick={() => onDeleteLesson(lesson)}
                    >
                      {deletingLessonId === lesson.id
                        ? 'Deleting...'
                        : 'Delete'}
                    </button>
                  </article>
                ))}
              </div>
            )}
          </section>

          <section
            id="uploaded-notes"
            className="peerlink-panel notes-panel"
          >
            <h2>Uploaded Notes</h2>
            <button
  type="button"
  onClick={() => setIsNoteUploadOpen(true)}
>
  + Upload New Note
</button>

            {notesError && (
  <p className="uploaded-lessons-error" role="alert">
    {notesError}
  </p>
)}

{isLoadingNotes ? (
  <p className="uploaded-lessons-empty">
    Loading your notes...
  </p>
) : uploadedNotes.length === 0 ? (
  <p className="uploaded-lessons-empty">
    You have not uploaded any notes yet.
  </p>
) : (
  <div className="peerlink-notes-list">
    {uploadedNotes.map((note) => (
      <div
        className="peerlink-note-row"
        key={note.id}
      >
        <div className="peerlink-note-file">
          <span className="peerlink-doc-icon">
            <UserIcon name="notes" />
          </span>

          <div>
            <strong>{note.title}</strong>
            <p>{note.fileName}</p>
            <small>
              {note.subject} · Year {note.academicYear} · Semester {note.semester}
            </small>
          </div>
        </div>

        <button
          type="button"
          className="peerlink-download-btn"
          aria-label={`Download ${note.fileName}`}
          onClick={() => {
            window.open(
              `http://localhost:8080/api/notes/${note.id}/download`,
              '_blank'
            )
          }}
        >
          <UserIcon name="download" />
        </button>
      </div>
    ))}
  </div>
)}
          </section>

          <section
            id="payments"
            className="peerlink-panel payment-panel"
          >
            <h2>Payments &amp; Lesson Earnings</h2>
            <p>
              Demo course income: <strong>{formatPaymentAmount(totalCourseIncome)}</strong>
            </p>

            {paymentsError ? (
              <p className="uploaded-lessons-error" role="alert">
                {paymentsError}
              </p>
            ) : isLoadingPayments ? (
              <p className="uploaded-lessons-empty">Loading course payments...</p>
            ) : coursePayments.length === 0 ? (
              <p className="uploaded-lessons-empty">
                No course purchases or lesson earnings yet.
              </p>
            ) : (
              <div className="peerlink-table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Date</th>
                      <th>Lesson</th>
                      <th>Account</th>
                      <th>Email</th>
                      <th>Amount</th>
                    </tr>
                  </thead>

                  <tbody>
                    {coursePayments.map((payment) => {
                      const isBuyer = payment.buyerId === currentUserId
                      const accountName = isBuyer ? payment.ownerName : payment.buyerName
                      const accountEmail = isBuyer ? payment.ownerEmail : payment.buyerEmail

                      return (
                        <tr key={payment.id}>
                          <td>{formatPaymentDate(payment.purchasedAt)}</td>
                          <td>
                            <strong>{payment.lessonTitle}</strong>
                            <br />
                            {payment.subject}
                          </td>
                          <td>{isBuyer ? `Owner: ${accountName}` : `Buyer: ${accountName}`}</td>
                          <td>{accountEmail}</td>
                          <td>{formatPaymentAmount(payment.amount)}</td>
                        </tr>
                      )
                    })}
                  </tbody>
                </table>
              </div>
            )}
          </section>
        </div>
      </main>

      {isUploadOpen && (
        <div className="peerlink-video-modal-backdrop">
          <section
            className="peerlink-video-dialog"
            role="dialog"
            aria-modal="true"
            aria-labelledby="video-upload-title"
          >
            <header className="peerlink-video-dialog-header">
              <div>
                <h2 id="video-upload-title">Upload a video</h2>
                <p>Share a lesson with the PeerLink course catalog.</p>
              </div>
              <button
                type="button"
                className="peerlink-video-close"
                onClick={() => setIsUploadOpen(false)}
                aria-label="Close upload form"
                disabled={isUploading}
              >
                ×
              </button>
            </header>

            <form className="peerlink-video-form" onSubmit={onVideoSubmit}>
              <label htmlFor="video-subject">Subject</label>
              <select id="video-subject" name="subject" defaultValue="" required>
                <option value="" disabled>Select a subject</option>
                {videoSubjects.map((subject) => (
                  <option value={subject} key={subject}>{subject}</option>
                ))}
              </select>

              <label htmlFor="video-description">Description</label>
              <textarea
                id="video-description"
                name="description"
                maxLength={5000}
                required
              />

              <label htmlFor="video-source">Video type</label>
              <select
                id="video-source"
                name="source"
                value={videoSource}
                onChange={onVideoSourceChange}
              >
                <option value="file">Upload a video file</option>
                <option value="link">Share a video link</option>
              </select>

              <label htmlFor="video-pricing">Course price</label>
              <select
                id="video-pricing"
                name="pricingType"
                value={videoPricing}
                onChange={(event) => setVideoPricing(event.target.value)}
              >
                <option value="free">Free</option>
                <option value="paid">Paid</option>
              </select>
              {videoPricing === 'paid' && (
                <>
                  <label htmlFor="video-price">Price (USD)</label>
                  <input
                    id="video-price"
                    name="price"
                    type="number"
                    min="0.01"
                    max="99999999.99"
                    step="0.01"
                    placeholder="9.99"
                    required
                  />
                </>
              )}

              {videoSource === 'file' ? (
                <>
                  <label htmlFor="video-file">Video file</label>
                  <input
                    id="video-file"
                    name="video"
                    type="file"
                    accept="video/*"
                    onChange={onVideoFileChange}
                  />
                  <span className="peerlink-video-file-info">
                    Choose a video up to 100 MB.
                  </span>
                </>
              ) : (
                <>
                  <label htmlFor="video-link">Video URL</label>
                  <input
                    id="video-link"
                    name="videoLink"
                    type="url"
                    placeholder="https://example.com/video"
                    required
                  />
                </>
              )}

              {uploadError && (
                <p className="peerlink-video-message error" role="alert">
                  {uploadError}
                </p>
              )}
              {uploadStatus && (
                <p className="peerlink-video-message" role="status">
                  {uploadStatus}
                </p>
              )}

              <div className="peerlink-video-form-actions">
                <button
                  type="button"
                  className="secondary"
                  onClick={() => setIsUploadOpen(false)}
                  disabled={isUploading}
                >
                  Close
                </button>
                <button type="submit" disabled={isUploading}>
                  {isUploading ? 'Uploading...' : 'Upload video'}
                </button>
              </div>
            </form>
          </section>
        </div>
      )}

      {isNoteUploadOpen && (
  <div className="peerlink-video-modal-backdrop">
    <section
      className="peerlink-video-dialog"
      role="dialog"
      aria-modal="true"
      aria-labelledby="note-upload-title"
    >
      <header className="peerlink-video-dialog-header">
        <div>
          <h2 id="note-upload-title">Upload Study Notes</h2>
          <p>Share your study materials with other students.</p>
        </div>

        <button
          type="button"
          onClick={() => setIsNoteUploadOpen(false)}
          aria-label="Close upload form"
        >
          ×
        </button>
      </header>

      <UploadNote
        onClose={() => setIsNoteUploadOpen(false)}
        onUploadSuccess={(savedNote) => {
          setUploadedNotes((previousNotes) => [
            savedNote,
            ...previousNotes,
          ])
        }}
      />
    </section>
  </div>
)}
    </div>
  )
}

export default User
