import './App.css'
import { Route, Routes } from 'react-router-dom'
import Home from './Pages/Home'
import Login from './Pages/Login'
import Register from './Pages/Register'
import Admin from './Pages/Admin'
import User from './Pages/User'
import Notes from './Pages/Note'
import Component from './Pages/component' 
import UploadNote from "./Pages/UploadNote"
import NoteDetails from './Pages/NoteDetails'
import SavedNotes from './Pages/SavedNotes'
import ProtectedRoute from './Pages/ProtectedRoute'

function App() {
  return (
    <Routes>
      <Route path="/" element={<Home />} />
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Register />} />
      <Route
  path="/admin"
  element={
    <ProtectedRoute allowedRole="ADMIN">
      <Admin />
    </ProtectedRoute>
  }
/>

<Route
  path="/user"
  element={
    <ProtectedRoute allowedRole="USER">
      <User />
    </ProtectedRoute>
  }
/>
      <Route path="/notes" element={<Notes />} />
      <Route path="/component" element={<Component />} />
      <Route path="/upload-notes" element={<UploadNote />} />
      <Route path="/notes/:id" element={<NoteDetails />} />
      <Route path="/saved-notes" element={<SavedNotes />} />
    </Routes>
  )
}

export default App
