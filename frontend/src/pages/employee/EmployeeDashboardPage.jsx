import { useEffect, useState } from 'react'
import { Box, Typography, Paper, Grid, CircularProgress, Alert } from '@mui/material'
import { getMyProfile } from '../../api/employeeSelfApi'

/**
 * Employee dashboard — Phase 2 shell. Confirms the employee lands here after login and that
 * /api/me/profile returns their own data. The remaining views (Attendance, Leaves, Salary,
 * Requests, Projects, Notifications) are built out in Phase 3.
 */
export default function EmployeeDashboardPage() {
  const [profile, setProfile] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let cancelled = false
    getMyProfile()
      .then(({ data }) => { if (!cancelled) setProfile(data) })
      .catch((err) => { if (!cancelled) setError(err.response?.data?.message || 'Could not load your profile') })
      .finally(() => { if (!cancelled) setLoading(false) })
    return () => { cancelled = true }
  }, [])

  return (
    <Box>
      <Typography variant="h5" fontWeight={700}>My Dashboard</Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
        Your workspace at a glance
      </Typography>

      {loading ? (
        <Box sx={{ display: 'flex', justifyContent: 'center', py: 6 }}><CircularProgress /></Box>
      ) : error ? (
        <Alert severity="error">{error}</Alert>
      ) : (
        <Grid container spacing={2}>
          <Grid item xs={12} md={6}>
            <Paper variant="outlined" elevation={0} sx={{ borderRadius: 2, p: 2.5 }}>
              <Typography fontWeight={700} sx={{ mb: 1 }}>Welcome, {profile?.fullName || 'Employee'}</Typography>
              <Typography variant="body2" color="text.secondary">{profile?.email}</Typography>
              <Typography variant="body2" color="text.secondary">
                {profile?.roleTitle}{profile?.department ? ` · ${profile.department}` : ''}
              </Typography>
            </Paper>
          </Grid>
          <Grid item xs={12} md={6}>
            <Paper variant="outlined" elevation={0} sx={{ borderRadius: 2, p: 2.5 }}>
              <Typography fontWeight={700} sx={{ mb: 1 }}>Quick links</Typography>
              <Typography variant="body2" color="text.secondary">
                Use the sidebar to view your attendance, apply for leave, check payslips,
                raise requests, and see your notifications.
              </Typography>
            </Paper>
          </Grid>
        </Grid>
      )}
    </Box>
  )
}
