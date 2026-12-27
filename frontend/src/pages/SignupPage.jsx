import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { Box, Paper, Typography, TextField, Button, Alert } from '@mui/material'
import { signup } from '../api/authApi'
import { useAuth } from '../context/AuthContext'

export default function SignupPage() {
  const [fullName, setFullName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)
  const navigate = useNavigate()
  const { loginUser } = useAuth()

  const handleSubmit = async (e) => {
    e.preventDefault()
    setError('')
    setLoading(true)
    try {
      const { data } = await signup(fullName, email, password, confirmPassword)
      loginUser(data.token, data.email, data.role, data.fullName, false, data.position)
      navigate('/dashboard')
    } catch (err) {
      setError(err.response?.data?.message || 'Signup failed. Please try again.')
    } finally {
      setLoading(false)
    }
  }

  return (
    <Box sx={{ minHeight: '100vh', bgcolor: '#2f4a3c', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
      <Paper elevation={0} sx={{ width: 380, p: 4, borderRadius: 2 }}>
        <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.5, mb: 3 }}>
          <Box sx={{ width: 40, height: 40, bgcolor: '#2f4a3c', color: '#fff', display: 'flex',
                     alignItems: 'center', justifyContent: 'center', borderRadius: 1, fontWeight: 700 }}>
            M
          </Box>
          <Box>
            <Typography fontWeight={700} lineHeight={1.2}>Meganar Technologies</Typography>
            <Typography variant="caption" color="text.secondary">HUMAN RESOURCE SYSTEM</Typography>
          </Box>
        </Box>

        <Typography variant="h5" fontWeight={700}>Welcome back</Typography>
        <Typography variant="body2" color="text.secondary" sx={{ mb: 3 }}>
          Create your account
        </Typography>

        {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

        <Box component="form" onSubmit={handleSubmit}>
          <Typography variant="caption" fontWeight={600}>FULL NAME</Typography>
          <TextField fullWidth size="small" placeholder="e.g. Priya Sharma" sx={{ mt: 0.5, mb: 2 }}
                     value={fullName} onChange={(e) => setFullName(e.target.value)} required />

          <Typography variant="caption" fontWeight={600}>EMAIL</Typography>
          <TextField fullWidth size="small" placeholder="admin@company.com" sx={{ mt: 0.5, mb: 2 }}
                     value={email} onChange={(e) => setEmail(e.target.value)} type="email" required />

          <Typography variant="caption" fontWeight={600}>PASSWORD</Typography>
          <TextField fullWidth size="small" placeholder="••••••••" sx={{ mt: 0.5, mb: 2 }}
                     value={password} onChange={(e) => setPassword(e.target.value)} type="password" required />

          <Typography variant="caption" fontWeight={600}>CONFIRM PASSWORD</Typography>
          <TextField fullWidth size="small" placeholder="••••••••" sx={{ mt: 0.5, mb: 3 }}
                     value={confirmPassword} onChange={(e) => setConfirmPassword(e.target.value)} type="password" required />

          <Button fullWidth type="submit" variant="contained" disabled={loading}
                  sx={{ bgcolor: '#2f4a3c', py: 1.2, '&:hover': { bgcolor: '#1f3327' } }}>
            {loading ? 'Signing up…' : 'Sign up →'}
          </Button>
        </Box>

        <Box sx={{ mt: 2, textAlign: 'center' }}>
          <Typography variant="body2">
            Already have an account? <Link to="/login">Log in</Link>
          </Typography>
        </Box>
      </Paper>
    </Box>
  )
}
