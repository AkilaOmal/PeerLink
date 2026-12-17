
import { useEffect, useState } from 'react'
import { Route, Routes, useNavigate } from 'react-router-dom'
import axios from 'axios'

import './App.css'
import Home from './Pages/Home'
import Login from './Pages/Login'
import Register from './Pages/Register'
import Admin from './Pages/Admin'
import User from './Pages/User'
import Course from './Pages/Course'
import Note from './Pages/Note'
import SavedNotes from './Pages/SavedNotes'
import NoteDetails from './Pages/NoteDetails'
import NoteRequests from './Pages/NoteRequests'

function App() {
  const navigate = useNavigate()
  const [sessionChecked, setSessionChecked] = useState(false)

  useEffect(() => {
    async function restoreSession() {
      try {
        const response = await axios.get(
          'http://localhost:8080/api/session',
          { withCredentials: true }
        )

        localStorage.setItem('peerlinkRole', response.data.role)
        localStorage.setItem('peerlinkUserId', response.data.id)

        if (window.location.pathname === '/login') {
          navigate(
            response.data.role === 'ADMIN' ? '/admin' : '/user'
          )
        }
      } catch (error) {
        if (error.response?.status === 401) {
          localStorage.removeItem('peerlinkRole')
          localStorage.removeItem('peerlinkUserId')
        } else {
          console.error('Session restoration failed:', error)
        }
      } finally {
        setSessionChecked(true)
      }
    }

    restoreSession()
  }, [navigate])

  if (!sessionChecked) {
    return <div>Loading PeerLink...</div>
  }

  return (
    <Routes>
      <Route path="/" element={<Home />} />
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Register />} />
      <Route path="/admin" element={<Admin />} />
      <Route path="/user" element={<User />} />
      <Route path="/courses" element={<Course />} />
      <Route path="/notes" element={<Note />} />
      <Route path="/saved-notes" element={<SavedNotes />} />
      <Route path="/notes/:id" element={<NoteDetails />} />
      <Route path="/note-requests" element={<NoteRequests />} />
    </Routes>
  )
}

export default App
