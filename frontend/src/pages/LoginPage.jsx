import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { Box, Paper, Typography, TextField, Button, Alert } from '@mui/material'
import { login } from '../api/authApi'
import { useAuth } from '../context/AuthContext'
import { landingPathFor } from '../utils/roles'

export default function LoginPage() {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)
  const navigate = useNavigate()
  const { loginUser } = useAuth()

  const handleSubmit = async (e) => {
    e.preventDefault()
    setError('')
    setLoading(true)
    try {
      const { data } = await login(email, password)
      loginUser(data.token, data.email, data.role, data.fullName, data.mustChangePassword, data.position)
      // The role comes from the server, not from anything the user chose.
      navigate(
        data.mustChangePassword ? '/change-password' : landingPathFor(data.role),
        { replace: true }
      )
    } catch (err) {
      setError(err.response?.data?.message || 'Login failed. Please try again.')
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
          Sign in to your account
        </Typography>

        {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

        <Box component="form" onSubmit={handleSubmit}>
          <Typography variant="caption" fontWeight={600}>EMAIL</Typography>
          <TextField fullWidth size="small" placeholder="admin@company.com" sx={{ mt: 0.5, mb: 2 }}
                     value={email} onChange={(e) => setEmail(e.target.value)} type="email" required />

          <Typography variant="caption" fontWeight={600}>PASSWORD</Typography>
          <TextField fullWidth size="small" placeholder="••••••••" sx={{ mt: 0.5, mb: 3 }}
                     value={password} onChange={(e) => setPassword(e.target.value)} type="password" required />

          <Button fullWidth type="submit" variant="contained" disabled={loading}
                  sx={{ bgcolor: '#2f4a3c', py: 1.2, '&:hover': { bgcolor: '#1f3327' } }}>
            {loading ? 'Signing in…' : 'Log In →'}
          </Button>
        </Box>

        <Box sx={{ mt: 2, bgcolor: '#f5f5f5', borderRadius: 1, p: 2, textAlign: 'center' }}>
          <Typography variant="body2">
            Do not have an account? <Link to="/signup">sign up here</Link>
          </Typography>
          <Typography variant="body2">
            <Link to="/forgot-password">Forgot Password?</Link>
          </Typography>
        </Box>
      </Paper>
    </Box>
  )
}
