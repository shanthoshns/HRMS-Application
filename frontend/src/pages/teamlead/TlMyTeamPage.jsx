import { useEffect, useState } from 'react'
import {
  Box, Typography, Grid, Paper, Avatar, Chip, Button, CircularProgress, Alert,
  Dialog, DialogTitle, DialogContent, DialogActions
} from '@mui/material'
import EmailIcon from '@mui/icons-material/MailOutline'
import PhoneIcon from '@mui/icons-material/PhoneOutlined'
import { getMyTeam } from '../../api/teamLeadApi'

const initials = (n) => (n ? n.trim().split(/\s+/).slice(0, 2).map((p) => p[0]).join('').toUpperCase() : '?')
const AVATAR_COLORS = ['#5b8def', '#8e5bef', '#e05b5b', '#2f8f5b', '#e0955b', '#2fa8a8']
const colorFor = (id) => AVATAR_COLORS[(Number(id) || 0) % AVATAR_COLORS.length]

const STATUS_STYLE = {
  ACTIVE: { label: 'Active', bgcolor: '#e6f4ea', color: '#2f4a3c' },
  ON_LEAVE: { label: 'On Leave', bgcolor: '#fdf0dc', color: '#8a5300' },
  INACTIVE: { label: 'Inactive', bgcolor: '#eceff1', color: '#5f6368' }
}
const styleFor = (s) => STATUS_STYLE[s] || { label: s || 'Unknown', bgcolor: '#f0f0f0', color: '#666' }

export default function TlMyTeamPage() {
  const [team, setTeam] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [profile, setProfile] = useState(null)

  useEffect(() => {
    let cancelled = false
    getMyTeam()
      .then(({ data }) => { if (!cancelled) setTeam(data) })
      .catch((err) => {
        if (!cancelled) setError(err.response?.data?.message || 'Could not load your team')
      })
      .finally(() => { if (!cancelled) setLoading(false) })
    return () => { cancelled = true }
  }, [])

  return (
    <Box>
      <Typography variant="h5" fontWeight={700}>My Team</Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
        {loading ? 'Loading…' : `${team.length} ${team.length === 1 ? 'member' : 'members'}`}
      </Typography>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

      {loading && (
        <Box sx={{ display: 'flex', justifyContent: 'center', py: 6 }}><CircularProgress size={26} /></Box>
      )}

      {!loading && team.length === 0 && !error && (
        <Paper variant="outlined" elevation={0} sx={{ p: 5, borderRadius: 2, textAlign: 'center' }}>
          <Typography color="text.secondary">
            No team members yet. HR can assign employees to report to you from the Employees screen.
          </Typography>
        </Paper>
      )}

      <Grid container spacing={2}>
        {team.map((m) => {
          const st = styleFor(m.status)
          return (
            <Grid item xs={12} sm={6} md={4} key={m.employeeId}>
              <Paper variant="outlined" elevation={0} sx={{ p: 2.5, borderRadius: 2, textAlign: 'center' }}>
                <Avatar sx={{ width: 52, height: 52, mx: 'auto', bgcolor: colorFor(m.employeeId), fontSize: 18 }}>
                  {initials(m.fullName)}
                </Avatar>
                <Typography fontWeight={700} sx={{ mt: 1 }}>{m.fullName}</Typography>
                <Typography fontSize={12.5} color="text.secondary">{m.roleTitle || '—'}</Typography>
                <Chip size="small" label={st.label}
                      sx={{ mt: 1, height: 22, fontSize: 11, fontWeight: 600, bgcolor: st.bgcolor, color: st.color }} />

                <Box sx={{ mt: 1.5, textAlign: 'left' }}>
                  <Typography fontSize={12.5} color="text.secondary" noWrap
                              sx={{ display: 'flex', alignItems: 'center', gap: 0.75 }}>
                    <EmailIcon sx={{ fontSize: 15 }} /> {m.email || '—'}
                  </Typography>
                  <Typography fontSize={12.5} color="text.secondary" noWrap
                              sx={{ display: 'flex', alignItems: 'center', gap: 0.75, mt: 0.5 }}>
                    <PhoneIcon sx={{ fontSize: 15 }} /> {m.phone || '—'}
                  </Typography>
                </Box>

                <Box sx={{ display: 'flex', gap: 1, mt: 2 }}>
                  <Button fullWidth size="small" variant="outlined"
                          href={m.email ? `mailto:${m.email}` : undefined} disabled={!m.email}>
                    Message
                  </Button>
                  <Button fullWidth size="small" variant="outlined" onClick={() => setProfile(m)}>
                    Profile
                  </Button>
                </Box>
              </Paper>
            </Grid>
          )
        })}
      </Grid>

      <Dialog open={Boolean(profile)} onClose={() => setProfile(null)} maxWidth="xs" fullWidth>
        <DialogTitle>Team Member Profile</DialogTitle>
        <DialogContent dividers>
          {profile && (
            <Box sx={{ textAlign: 'center' }}>
              <Avatar sx={{ width: 64, height: 64, mx: 'auto', bgcolor: colorFor(profile.employeeId), fontSize: 22 }}>
                {initials(profile.fullName)}
              </Avatar>
              <Typography fontWeight={700} sx={{ mt: 1 }}>{profile.fullName}</Typography>
              <Typography fontSize={13} color="text.secondary">
                {profile.roleTitle}{profile.department ? ` · ${profile.department}` : ''}
              </Typography>
              <Grid container spacing={1.5} sx={{ mt: 1.5, textAlign: 'left' }}>
                {[
                  ['Email', profile.email], ['Phone', profile.phone],
                  ['Department', profile.department], ['Status', styleFor(profile.status).label],
                  ['Joined', profile.joiningDate]
                ].map(([k, v]) => (
                  <Grid item xs={6} key={k}>
                    <Typography fontSize={11} color="text.secondary" sx={{ textTransform: 'uppercase' }}>{k}</Typography>
                    <Typography fontSize={13.5}>{v || '—'}</Typography>
                  </Grid>
                ))}
              </Grid>
            </Box>
          )}
        </DialogContent>
        <DialogActions sx={{ p: 2 }}>
          <Button onClick={() => setProfile(null)}>Close</Button>
        </DialogActions>
      </Dialog>
    </Box>
  )
}
