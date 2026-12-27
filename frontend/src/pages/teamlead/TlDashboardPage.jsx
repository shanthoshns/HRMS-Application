import { useEffect, useState } from 'react'
import { Box, Typography, Grid, Paper, Avatar, Chip, Skeleton, Alert, Divider } from '@mui/material'
import { getTlDashboard } from '../../api/teamLeadApi'
import TeamPicker from '../../components/TeamPicker'
import { useAuth } from '../../context/AuthContext'
import { isOversight } from '../../utils/roles'

const initials = (n) => (n ? n.trim().split(/\s+/).slice(0, 2).map((p) => p[0]).join('').toUpperCase() : '?')

const AVATAR_COLORS = ['#5b8def', '#8e5bef', '#e05b5b', '#2f8f5b', '#e0955b', '#2fa8a8']
const colorFor = (id) => AVATAR_COLORS[(Number(id) || 0) % AVATAR_COLORS.length]

const STATUS_STYLE = {
  ACTIVE: { label: 'Active', bgcolor: '#e6f4ea', color: '#2f4a3c' },
  ON_LEAVE: { label: 'On Leave', bgcolor: '#fdf0dc', color: '#8a5300' },
  INACTIVE: { label: 'Inactive', bgcolor: '#eceff1', color: '#5f6368' }
}
const styleFor = (s) => STATUS_STYLE[s] || { label: s || 'Unknown', bgcolor: '#f0f0f0', color: '#666' }

export default function TlDashboardPage() {
  const { user } = useAuth()
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [managerId, setManagerId] = useState(null)

  useEffect(() => {
    let cancelled = false
    // HR/Admin must pick a lead first; a lead loads their own team automatically.
    if (isOversight(user) && !managerId) {
      setData(null); setLoading(false); setError('')
      return () => { cancelled = true }
    }
    setLoading(true)
    getTlDashboard(managerId)
      .then(({ data: d }) => { if (!cancelled) setData(d) })
      .catch((err) => {
        if (!cancelled) setError(err.response?.data?.message || 'Could not load your dashboard')
      })
      .finally(() => { if (!cancelled) setLoading(false) })
    return () => { cancelled = true }
  }, [managerId, user])

  const Stat = ({ label, value, sub, accent }) => (
    <Grid item xs={12} sm={6} md={3}>
      <Paper variant="outlined" elevation={0} sx={{ p: 2.5, borderRadius: 2, borderTop: `3px solid ${accent}` }}>
        <Typography variant="body2" color="text.secondary">{label}</Typography>
        <Typography variant="h4" fontWeight={700} sx={{ my: 0.5 }}>
          {loading ? <Skeleton width={44} height={40} /> : value}
        </Typography>
        <Typography variant="caption" color="text.secondary">{sub}</Typography>
      </Paper>
    </Grid>
  )

  return (
    <Box>
      <Typography variant="h5" fontWeight={700}>Team Lead Dashboard</Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>Team overview and activity</Typography>

      <TeamPicker value={managerId} onChange={setManagerId} />

      {isOversight(user) && !managerId && (
        <Alert severity="info" sx={{ mb: 2 }}>
          Choose a team lead above to view their dashboard.
        </Alert>
      )}

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

      <Grid container spacing={2}>
        <Stat label="Total team" value={data?.totalTeam ?? 0} sub="In your team" accent="#5b8def" />
        <Stat label="Present today" value={data?.presentToday ?? 0} sub="Marked present" accent="#2f8f5b" />
        <Stat label="On leave" value={data?.onLeaveToday ?? 0} sub="Currently away" accent="#e0955b" />
        <Stat label="Leave requests" value={data?.pendingLeaveRequests ?? 0} sub="Awaiting approval" accent="#e05b5b" />
      </Grid>

      <Grid container spacing={2} sx={{ mt: 0.5 }}>
        <Grid item xs={12} md={6}>
          <Paper variant="outlined" elevation={0} sx={{ p: 2.5, borderRadius: 2, height: '100%' }}>
            <Typography fontWeight={700} sx={{ mb: 1.5 }}>Team Members</Typography>

            {loading && [1, 2, 3].map((i) => (
              <Box key={i} sx={{ display: 'flex', gap: 1.5, py: 1.2 }}>
                <Skeleton variant="circular" width={32} height={32} />
                <Box sx={{ flex: 1 }}><Skeleton width="45%" /><Skeleton width="30%" height={12} /></Box>
              </Box>
            ))}

            {!loading && (data?.team ?? []).length === 0 && (
              <Typography color="text.secondary" sx={{ py: 3, textAlign: 'center' }}>
                No one reports to you yet. Ask HR to set you as their reporting manager.
              </Typography>
            )}

            {!loading && (data?.team ?? []).map((m, i) => {
              const st = styleFor(m.status)
              return (
                <Box key={m.employeeId}>
                  {i > 0 && <Divider />}
                  <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.5, py: 1.2 }}>
                    <Avatar sx={{ width: 32, height: 32, fontSize: 12, bgcolor: colorFor(m.employeeId) }}>
                      {initials(m.fullName)}
                    </Avatar>
                    <Box sx={{ flex: 1, minWidth: 0 }}>
                      <Typography fontSize={13} fontWeight={600} noWrap>{m.fullName}</Typography>
                      <Typography fontSize={11.5} color="text.secondary" noWrap>
                        {m.roleTitle || '—'}{m.department ? ` · ${m.department}` : ''}
                      </Typography>
                    </Box>
                    <Chip size="small" label={st.label}
                          sx={{ height: 22, fontSize: 11, fontWeight: 600, bgcolor: st.bgcolor, color: st.color }} />
                  </Box>
                </Box>
              )
            })}
          </Paper>
        </Grid>

        <Grid item xs={12} md={6}>
          <Paper variant="outlined" elevation={0} sx={{ p: 2.5, borderRadius: 2, height: '100%' }}>
            <Typography fontWeight={700} sx={{ mb: 1.5 }}>Task Summary</Typography>
            <Box sx={{ py: 5, textAlign: 'center' }}>
              <Typography color="text.secondary" fontSize={14}>
                Task tracking arrives with the Project Board.
              </Typography>
              <Typography color="text.secondary" fontSize={12} sx={{ mt: 0.5 }}>
                This panel will show To Do / In Progress / Done once projects are set up.
              </Typography>
            </Box>
          </Paper>
        </Grid>
      </Grid>
    </Box>
  )
}
