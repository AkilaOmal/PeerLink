
import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import axios from 'axios'
import '../Pages/Home.css'

function Navbar() {
  const navigate = useNavigate()

  const role = localStorage.getItem('peerlinkRole')
  const isLoggedIn = role === 'USER' || role === 'ADMIN'
  const accountPath = role === 'ADMIN' ? '/admin' : '/user'

  const [notifications, setNotifications] = useState([])
  const [showNotifications, setShowNotifications] = useState(false)

  // Load notifications from the backend
  async function fetchNotifications() {
    if (!isLoggedIn) {
      setNotifications([])
      return
    }

    try {
      const response = await axios.get(
        'http://localhost:8080/api/notifications',
        { withCredentials: true }
      )

      setNotifications(response.data)
    } catch (error) {
      console.error('Failed to load notifications:', error)
    }
  }

  // Load notifications when the navbar appears
  // Automatically refresh notifications every 30 seconds
useEffect(() => {
  fetchNotifications()

  if (!isLoggedIn) {
    return
  }

  const intervalId = setInterval(() => {
    fetchNotifications()
  }, 30000)

  return () => {
    clearInterval(intervalId)
  }
}, [isLoggedIn])

  // Calculate unread notification count
  const unreadCount = notifications.filter(
    notification => !notification.read
  ).length

  // Mark a notification as read and navigate
  async function handleNotificationClick(notification) {
    try {
      if (!notification.read) {
        await axios.put(
          `http://localhost:8080/api/notifications/${notification.id}/read`,
          {},
          { withCredentials: true }
        )

        setNotifications(previous =>
          previous.map(item =>
            item.id === notification.id
              ? { ...item, read: true }
              : item
          )
        )
      }

      setShowNotifications(false)

      if (notification.noteRequestId) {
        navigate('/note-requests')
      } else if (notification.noteId) {
        navigate(`/notes/${notification.noteId}`)
      }
    } catch (error) {
      console.error('Failed to open notification:', error)
    }
  }
  // Mark all notifications as read
  async function handleMarkAllAsRead() {
    try {
      await axios.put(
        'http://localhost:8080/api/notifications/read-all',
        {},
        { withCredentials: true }
      )

      setNotifications(previous =>
        previous.map(notification => ({
          ...notification,
          read: true
        }))
      )
    } catch (error) {
      console.error('Failed to mark all notifications as read:', error)
    }
  }
  async function onLogout() {
    try {
      await axios.post(
        'http://localhost:8080/api/logout',
        {},
        { withCredentials: true }
      )
    } catch (error) {
      console.error('Logout request failed:', error)
    } finally {
      localStorage.removeItem('peerlinkRole')
      localStorage.removeItem('peerlinkUserId')
      setNotifications([])
      navigate('/login')
    }
  }

  return (
    <header className="home-header">
      <Link className="home-brand" to="/" aria-label="PeerLink home">
        Peer<span>Link</span>
      </Link>

      <nav className="home-nav" aria-label="Main navigation">
        <Link className="home-nav-link" to="/">
          Home
        </Link>

        <Link className="home-nav-link" to="/courses">
          Courses
        </Link>

        <Link className="home-nav-link" to="/notes">
          Notes
        </Link>

        <Link className="home-nav-link" to="/saved-notes">
          Saved Notes
        </Link>

        <Link className="home-nav-link" to="/#about">
          About
        </Link>
      </nav>

      <div className="home-header-actions">
        {isLoggedIn ? (
          <>
            <div className="notification-container">
              <button
                type="button"
                className="notification-bell"
                onClick={() => {
                  setShowNotifications(!showNotifications)
                  fetchNotifications()
                }}
                aria-label="Notifications"
              >
                🔔

                {unreadCount > 0 && (
                  <span className="notification-count">
                    {unreadCount}
                  </span>
                )}
              </button>

              {showNotifications && (
                <div className="notification-dropdown">
                  <div className="notification-header">
  <div className="notification-header-info">
    <h3>Notifications</h3>
    <span>{unreadCount} unread</span>
  </div>

  <button
    type="button"
    className="notification-close"
    onClick={() => setShowNotifications(false)}
    aria-label="Close notifications"
  >
    ×
  </button>
</div>
{unreadCount > 0 && (
  <button
    type="button"
    className="notification-mark-all"
    onClick={handleMarkAllAsRead}
  >
    Mark all as read
  </button>
)}
                  {notifications.length === 0 ? (
                    <p className="notification-empty">
                      You have no notifications.
                    </p>
                  ) : (
                    <div className="notification-list">
                      {notifications.map(notification => (
                        <button
                          key={notification.id}
                          type="button"
                          className={`notification-item ${
                            notification.read ? '' : 'unread'
                          }`}
                          onClick={() =>
                            handleNotificationClick(notification)
                          }
                        >
                          <span>{notification.message}</span>

                          <small>
                            {notification.createdAt
                              ? new Date(
                                  notification.createdAt
                                ).toLocaleString()
                              : ''}
                          </small>
                        </button>
                      ))}
                    </div>
                  )}

                  <button
                    type="button"
                    className="notification-refresh"
                    onClick={fetchNotifications}
                  >
                    Refresh notifications
                  </button>
                </div>
              )}
            </div>

            <Link className="home-login-button" to={accountPath}>
              Account
            </Link>

            <button
              className="home-register-link"
              type="button"
              onClick={onLogout}
            >
              Logout
            </button>
          </>
        ) : (
          <>
            <Link className="home-login-button" to="/login">
              Login
            </Link>

            <Link className="home-register-link" to="/register">
              Go to Register
            </Link>
          </>
        )}
      </div>
    </header>
  )
}

export default Navbar
