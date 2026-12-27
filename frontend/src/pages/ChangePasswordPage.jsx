import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Box, Paper, Typography, TextField, Button, Alert } from '@mui/material'
import { changePassword } from '../api/authApi'
import { useAuth } from '../context/AuthContext'
import { landingPathFor } from '../utils/roles'
import { displayName } from '../utils/user'

/**
 * Mandatory password change after signing in with an emailed temporary password.
 *
 * Also reachable voluntarily from a normal session. The server is the real gate: while
 * users.must_change_password is set, every other API call is refused, so there is nothing
 * to gain by navigating away from this screen.
 */
export default function ChangePasswordPage() {
  const { user, logoutUser, clearPasswordChangeFlag } = useAuth()
  const navigate = useNavigate()

  const [currentPassword, setCurrentPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  const firstLogin = Boolean(user?.mustChangePassword)

  const handleSubmit = async (e) => {
    e.preventDefault()
    setError('')

    if (newPassword.length < 8) {
      setError('Your new password must be at least 8 characters.')
      return
    }
    if (newPassword !== confirmPassword) {
      setError('The two new passwords do not match.')
      return
    }
    if (newPassword === currentPassword) {
      setError('Please choose a password different from the temporary one.')
      return
    }

    setLoading(true)
    try {
      await changePassword(currentPassword, newPassword, confirmPassword)
      clearPasswordChangeFlag()
      navigate(landingPathFor(user?.role), { replace: true })
    } catch (err) {
      setError(err.response?.data?.message || 'Could not change your password. Please try again.')
    } finally {
      setLoading(false)
    }
  }

  const handleSignOut = () => {
    logoutUser()
    navigate('/login', { replace: true })
  }

  return (
    <Box sx={{ minHeight: '100vh', bgcolor: '#2f4a3c', display: 'flex',
               alignItems: 'center', justifyContent: 'center', p: 2 }}>
      <Paper elevation={0} sx={{ width: 420, p: 4, borderRadius: 2 }}>
        <Typography variant="h5" fontWeight={700}>
          {firstLogin ? 'Set your password' : 'Change password'}
        </Typography>
        <Typography variant="body2" color="text.secondary" sx={{ mb: 3 }}>
          {firstLogin
            ? `Welcome, ${displayName(user)}. For security, replace the temporary password from your email before continuing.`
            : 'Choose a new password for your account.'}
        </Typography>

        {firstLogin && (
          <Alert severity="info" sx={{ mb: 2 }}>
            The rest of the system stays locked until this is done.
          </Alert>
        )}

        {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

        <Box component="form" onSubmit={handleSubmit}>
          <Typography variant="caption" fontWeight={600}>
            {firstLogin ? 'TEMPORARY PASSWORD' : 'CURRENT PASSWORD'}
          </Typography>
          <TextField fullWidth size="small" type="password" required sx={{ mt: 0.5, mb: 2 }}
                     value={currentPassword} onChange={(e) => setCurrentPassword(e.target.value)} />

          <Typography variant="caption" fontWeight={600}>NEW PASSWORD</Typography>
          <TextField fullWidth size="small" type="password" required sx={{ mt: 0.5, mb: 2 }}
                     helperText="At least 8 characters."
                     value={newPassword} onChange={(e) => setNewPassword(e.target.value)} />

          <Typography variant="caption" fontWeight={600}>CONFIRM NEW PASSWORD</Typography>
          <TextField fullWidth size="small" type="password" required sx={{ mt: 0.5, mb: 3 }}
                     value={confirmPassword} onChange={(e) => setConfirmPassword(e.target.value)} />

          <Button fullWidth type="submit" variant="contained" disabled={loading}
                  sx={{ bgcolor: '#2f4a3c', py: 1.2, '&:hover': { bgcolor: '#25392e' } }}>
            {loading ? 'SAVING…' : 'CHANGE PASSWORD →'}
          </Button>
        </Box>

        <Box sx={{ textAlign: 'center', mt: 2 }}>
          <Button size="small" onClick={handleSignOut} sx={{ textTransform: 'none' }}>
            Sign out
          </Button>
        </Box>
      </Paper>
    </Box>
  )
}
