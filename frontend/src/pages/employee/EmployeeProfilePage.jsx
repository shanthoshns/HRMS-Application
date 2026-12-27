import { useEffect, useState } from 'react'
import {
  Box, Typography, Paper, Grid, Avatar, CircularProgress, Alert,
  Button, TextField, Snackbar
} from '@mui/material'
import EditIcon from '@mui/icons-material/EditOutlined'
import { getMyProfile, updateMyProfile } from '../../api/employeeSelfApi'
import { initials } from '../../utils/user'

function fmtDate(iso) {
  if (!iso) return '—'
  const d = new Date(iso)
  return Number.isNaN(d.getTime()) ? '—'
    : d.toLocaleDateString('en-GB', { day: '2-digit', month: '2-digit', year: 'numeric' })
}

/** One labelled detail card (EMAIL, PHONE, etc.) as in the Figma. */
function DetailCard({ label, value }) {
  return (
    <Paper variant="outlined" elevation={0} sx={{ borderRadius: 2, p: 2, height: '100%' }}>
      <Typography variant="caption" color="text.secondary" sx={{ letterSpacing: 0.5 }}>
        {label}
      </Typography>
      <Typography sx={{ mt: 0.5 }} noWrap>{value || '—'}</Typography>
    </Paper>
  )
}

export default function EmployeeProfilePage() {
  const [profile, setProfile] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [editing, setEditing] = useState(false)
  const [phone, setPhone] = useState('')
  const [saving, setSaving] = useState(false)
  const [snack, setSnack] = useState({ open: false, message: '', severity: 'success' })

  const load = () => {
    setLoading(true)
    getMyProfile()
      .then(({ data }) => { setProfile(data); setPhone(data.phone || '') })
      .catch((err) => setError(err.response?.data?.message || 'Could not load your profile'))
      .finally(() => setLoading(false))
  }

  useEffect(() => { load() }, [])

  const save = async () => {
    setSaving(true)
    try {
      const { data } = await updateMyProfile({ phone })
      setProfile(data)
      setEditing(false)
      setSnack({ open: true, message: 'Profile updated', severity: 'success' })
    } catch (err) {
      setSnack({ open: true, message: err.response?.data?.message || 'Could not update profile', severity: 'error' })
    } finally {
      setSaving(false)
    }
  }

  if (loading) {
    return <Box sx={{ display: 'flex', justifyContent: 'center', py: 6 }}><CircularProgress /></Box>
  }
  if (error) {
    return <Alert severity="error">{error}</Alert>
  }

  return (
    <Box>
      <Typography variant="h5" fontWeight={700}>My Profile</Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
        Your personal details
      </Typography>

      {/* Header card — green banner with avatar, name, role, email */}
      <Paper elevation={0}
             sx={{ borderRadius: 2, p: 3, mb: 2, bgcolor: '#2f4a3c', color: '#fff',
                   display: 'flex', alignItems: 'center', gap: 2.5 }}>
        <Avatar sx={{ width: 64, height: 64, bgcolor: '#456e58', fontSize: 22 }}>
          {initials(profile)}
        </Avatar>
        <Box>
          <Typography variant="h6" fontWeight={700}>{profile?.fullName}</Typography>
          <Typography variant="body2" sx={{ opacity: 0.85 }}>
            {profile?.roleTitle}{profile?.departmentName ? ` · ${profile.departmentName}` : ''}
          </Typography>
          <Typography variant="body2" sx={{ opacity: 0.85 }}>{profile?.email}</Typography>
        </Box>
        <Box sx={{ ml: 'auto' }}>
          {!editing && (
            <Button size="small" startIcon={<EditIcon />}
                    onClick={() => setEditing(true)}
                    sx={{ color: '#fff', borderColor: 'rgba(255,255,255,0.5)' }}
                    variant="outlined">
              Edit
            </Button>
          )}
        </Box>
      </Paper>

      {/* Detail cards */}
      <Grid container spacing={2}>
        <Grid item xs={12} sm={6} md={2.4}><DetailCard label="EMAIL" value={profile?.email} /></Grid>
        <Grid item xs={12} sm={6} md={2.4}>
          {editing ? (
            <Paper variant="outlined" elevation={0} sx={{ borderRadius: 2, p: 2 }}>
              <Typography variant="caption" color="text.secondary">PHONE</Typography>
              <TextField fullWidth size="small" value={phone} sx={{ mt: 0.5 }}
                         onChange={(e) => setPhone(e.target.value)} />
            </Paper>
          ) : (
            <DetailCard label="PHONE" value={profile?.phone} />
          )}
        </Grid>
        <Grid item xs={12} sm={6} md={2.4}><DetailCard label="DEPARTMENT" value={profile?.departmentName} /></Grid>
        <Grid item xs={12} sm={6} md={2.4}><DetailCard label="ROLE" value={profile?.roleTitle} /></Grid>
        <Grid item xs={12} sm={6} md={2.4}><DetailCard label="JOINING DATE" value={fmtDate(profile?.joiningDate)} /></Grid>
      </Grid>

      {editing && (
        <Box sx={{ mt: 2, display: 'flex', gap: 1 }}>
          <Button variant="contained" disabled={saving}
                  sx={{ bgcolor: '#2f4a3c', '&:hover': { bgcolor: '#25392e' } }}
                  onClick={save}>
            Save
          </Button>
          <Button variant="text" disabled={saving}
                  onClick={() => { setEditing(false); setPhone(profile?.phone || '') }}>
            Cancel
          </Button>
        </Box>
      )}

      <Snackbar open={snack.open} autoHideDuration={3000}
                onClose={() => setSnack({ ...snack, open: false })}>
        <Alert severity={snack.severity} onClose={() => setSnack({ ...snack, open: false })}>
          {snack.message}
        </Alert>
      </Snackbar>
    </Box>
  )
}
