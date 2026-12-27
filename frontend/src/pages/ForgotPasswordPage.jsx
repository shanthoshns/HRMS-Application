import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import {
  Box, Paper, Typography, TextField, Button, Alert, InputAdornment, IconButton
} from '@mui/material'
import VisibilityIcon from '@mui/icons-material/Visibility'
import VisibilityOffIcon from '@mui/icons-material/VisibilityOff'
import { requestPasswordReset, resetPassword } from '../api/authApi'

/**
 * Forgot-password, in two steps:
 *   1. 'request' — enter the email; the server emails a single-use code.
 *   2. 'confirm' — enter that code with a new password.
 *
 * Ownership is proven by the emailed code, so knowing an address is no longer enough to
 * change its password. The server returns the same message in step 1 whether or not the
 * email is registered, so this screen cannot be used to probe for accounts.
 */
export default function ForgotPasswordPage() {
  const [step, setStep] = useState('request')
  const [email, setEmail] = useState('')
  const [token, setToken] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [showNew, setShowNew] = useState(false)
  const [showConfirm, setShowConfirm] = useState(false)
  const [error, setError] = useState('')
  const [info, setInfo] = useState('')
  const [success, setSuccess] = useState('')
  const [loading, setLoading] = useState(false)
  const navigate = useNavigate()

  const handleRequest = async (e) => {
    e.preventDefault()
    setError(''); setInfo(''); setSuccess('')
    setLoading(true)
    try {
      const { data } = await requestPasswordReset(email)
      setInfo(data?.message || 'If that email is registered, a reset code has been sent.')
      setStep('confirm')
    } catch (err) {
      setError(err.response?.data?.message || 'Could not send a reset code. Please try again.')
    } finally {
      setLoading(false)
    }
  }

  const handleConfirm = async (e) => {
    e.preventDefault()
    setError(''); setSuccess('')

    // Cheap client-side checks; the backend validates all of this again.
    if (!token.trim()) {
      setError('Enter the code from the email.')
      return
    }
    if (newPassword.length < 8) {
      setError('Password must be at least 8 characters.')
      return
    }
    if (newPassword !== confirmPassword) {
      setError('Passwords do not match.')
      return
    }

    setLoading(true)
    try {
      const { data } = await resetPassword(email, token.trim(), newPassword, confirmPassword)
      setSuccess(data?.message || 'Password updated successfully. Redirecting to sign in…')
      setTimeout(() => navigate('/login'), 1500)
    } catch (err) {
      setError(err.response?.data?.message || 'Could not reset the password. Please try again.')
    } finally {
      setLoading(false)
    }
  }

  /** Shared show/hide toggle for the two password fields. */
  const eyeToggle = (shown, setShown) => ({
    endAdornment: (
      <InputAdornment position="end">
        <IconButton
          size="small"
          onClick={() => setShown(!shown)}
          edge="end"
          aria-label={shown ? 'Hide password' : 'Show password'}
        >
          {shown ? <VisibilityOffIcon fontSize="small" /> : <VisibilityIcon fontSize="small" />}
        </IconButton>
      </InputAdornment>
    )
  })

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

        <Typography variant="h5" fontWeight={700}>Reset your password</Typography>
        <Typography variant="body2" color="text.secondary" sx={{ mb: 3 }}>
          {step === 'request'
            ? "Enter your email and we'll send you a reset code."
            : 'Enter the code from your email and choose a new password.'}
        </Typography>

        {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
        {info && <Alert severity="info" sx={{ mb: 2 }}>{info}</Alert>}
        {success && <Alert severity="success" sx={{ mb: 2 }}>{success}</Alert>}

        {step === 'request' ? (
          <Box component="form" onSubmit={handleRequest}>
            <Typography variant="caption" fontWeight={600}>EMAIL</Typography>
            <TextField
              fullWidth size="small" type="email" required placeholder="you@company.com"
              sx={{ mt: 0.5, mb: 3 }}
              value={email} onChange={(e) => setEmail(e.target.value)}
            />
            <Button
              fullWidth type="submit" variant="contained" disabled={loading}
              sx={{ bgcolor: '#2f4a3c', py: 1.2, '&:hover': { bgcolor: '#1f3327' } }}
            >
              {loading ? 'Sending…' : 'SEND RESET CODE'}
            </Button>
          </Box>
        ) : (
          <Box component="form" onSubmit={handleConfirm}>
            <Typography variant="caption" fontWeight={600}>RESET CODE</Typography>
            <TextField
              fullWidth size="small" required placeholder="Paste the code from your email"
              sx={{ mt: 0.5, mb: 2 }}
              value={token} onChange={(e) => setToken(e.target.value)}
            />

            <Typography variant="caption" fontWeight={600}>NEW PASSWORD</Typography>
            <TextField
              fullWidth size="small" required placeholder="••••••••"
              type={showNew ? 'text' : 'password'}
              sx={{ mt: 0.5, mb: 2 }}
              value={newPassword} onChange={(e) => setNewPassword(e.target.value)}
              InputProps={eyeToggle(showNew, setShowNew)}
            />

            <Typography variant="caption" fontWeight={600}>RE-ENTER NEW PASSWORD</Typography>
            <TextField
              fullWidth size="small" required placeholder="••••••••"
              type={showConfirm ? 'text' : 'password'}
              sx={{ mt: 0.5, mb: 3 }}
              value={confirmPassword} onChange={(e) => setConfirmPassword(e.target.value)}
              InputProps={eyeToggle(showConfirm, setShowConfirm)}
            />

            <Button
              fullWidth type="submit" variant="contained" disabled={loading}
              sx={{ bgcolor: '#2f4a3c', py: 1.2, '&:hover': { bgcolor: '#1f3327' } }}
            >
              {loading ? 'Saving…' : 'SAVE PASSWORD'}
            </Button>

            <Button
              fullWidth variant="text" size="small" sx={{ mt: 1 }}
              onClick={() => { setStep('request'); setError(''); setInfo(''); setToken('') }}
            >
              Use a different email
            </Button>
          </Box>
        )}

        <Box sx={{ mt: 2, bgcolor: '#f5f5f5', borderRadius: 1, p: 2, textAlign: 'center' }}>
          <Typography variant="body2">
            Remembered it? <Link to="/login">Back to sign in</Link>
          </Typography>
        </Box>
      </Paper>
    </Box>
  )
}
