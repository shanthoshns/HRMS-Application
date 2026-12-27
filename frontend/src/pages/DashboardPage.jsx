import { Box, Typography, Grid, Paper, Avatar, Chip, Divider, Skeleton, Alert } from '@mui/material'
import { useDashboard } from '../hooks/useDashboard'

/** "2025-06-10" -> "10 Jun" */
function formatDay(isoDate) {
  if (!isoDate) return '—'
  const d = new Date(`${isoDate}T00:00:00`)
  if (Number.isNaN(d.getTime())) return isoDate
  return d.toLocaleDateString('en-GB', { day: '2-digit', month: 'short' })
}

function initials(name) {
  if (!name) return '?'
  return name
    .trim()
    .split(/\s+/)
    .slice(0, 2)
    .map((part) => part[0])
    .join('')
    .toUpperCase()
}

const STATUS_COLORS = {
  ACTIVE: { color: '#1b5e20', bg: '#e6f4ea' },
  ON_LEAVE: { color: '#8a5300', bg: '#fdf0dc' },
  INACTIVE: { color: '#5f6368', bg: '#eceff1' }
}

function StatusChip({ status }) {
  const label = (status || '').replace(/_/g, ' ').toLowerCase()
  const palette = STATUS_COLORS[status] || STATUS_COLORS.INACTIVE
  return (
    <Chip
      size="small"
      label={label.charAt(0).toUpperCase() + label.slice(1)}
      sx={{
        height: 22,
        fontSize: 11,
        fontWeight: 600,
        color: palette.color,
        bgcolor: palette.bg
      }}
    />
  )
}

function Panel({ title, children }) {
  return (
    <Paper sx={{ p: 2.5, borderRadius: 2, height: '100%' }} elevation={0} variant="outlined">
      <Typography variant="subtitle1" fontWeight={700} sx={{ mb: 1.5 }}>{title}</Typography>
      {children}
    </Paper>
  )
}

function EmptyRow({ message }) {
  return (
    <Typography variant="body2" color="text.secondary" sx={{ py: 3, textAlign: 'center' }}>
      {message}
    </Typography>
  )
}

function ListSkeleton({ rows = 4 }) {
  return (
    <Box>
      {Array.from({ length: rows }).map((_, i) => (
        <Box key={i} sx={{ display: 'flex', alignItems: 'center', gap: 1.5, py: 1.2 }}>
          <Skeleton variant="circular" width={32} height={32} />
          <Box sx={{ flex: 1 }}>
            <Skeleton width="45%" height={16} />
            <Skeleton width="30%" height={13} />
          </Box>
        </Box>
      ))}
    </Box>
  )
}

export default function DashboardPage() {
  const { stats, recruitment, recentEmployees, pendingLeaveRequests, loading, error } = useDashboard()

  const StatCard = ({ label, value, sub }) => (
    <Paper sx={{ p: 2.5, borderRadius: 2, borderTop: '3px solid #2f4a3c' }} elevation={0} variant="outlined">
      <Typography variant="body2" color="text.secondary">{label}</Typography>
      <Typography variant="h4" fontWeight={700} sx={{ my: 0.5 }}>
        {loading ? <Skeleton width={48} height={40} /> : value}
      </Typography>
      <Typography variant="caption" color="text.secondary">{sub}</Typography>
    </Paper>
  )

  return (
    <Box>
      <Typography variant="h5" fontWeight={700} sx={{ mb: 3 }}>Dashboard</Typography>

      {error && (
        <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>
      )}

      <Grid container spacing={2}>
        <Grid item xs={12} sm={6} md={3}>
          <StatCard label="Total Employees" value={stats?.totalEmployees ?? 0} sub="Active staff" />
        </Grid>
        <Grid item xs={12} sm={6} md={3}>
          <StatCard label="Present Today" value={stats?.presentToday ?? 0} sub="Marked present" />
        </Grid>
        <Grid item xs={12} sm={6} md={3}>
          <StatCard label="On Leave" value={stats?.onLeave ?? 0} sub="Approved leaves" />
        </Grid>
        <Grid item xs={12} sm={6} md={3}>
          <StatCard label="Pending Requests" value={stats?.pendingRequests ?? 0} sub="Awaiting approval" />
        </Grid>
      </Grid>

      <Grid container spacing={2} sx={{ mt: 0.5 }}>
        {/* ---------------------------------------------- Recent Employees */}
        <Grid item xs={12} md={6}>
          <Panel title="Recent Employees">
            {loading ? (
              <ListSkeleton />
            ) : recentEmployees.length === 0 ? (
              <EmptyRow message="No employees added yet." />
            ) : (
              recentEmployees.map((emp, i) => (
                <Box key={emp.employeeId}>
                  {i > 0 && <Divider />}
                  <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.5, py: 1.2 }}>
                    <Avatar sx={{ width: 32, height: 32, fontSize: 12, bgcolor: '#dcece2', color: '#2f4a3c' }}>
                      {initials(emp.fullName)}
                    </Avatar>
                    <Box sx={{ flex: 1, minWidth: 0 }}>
                      <Typography fontSize={13} fontWeight={600} noWrap>{emp.fullName}</Typography>
                      <Typography fontSize={11.5} color="text.secondary" noWrap>
                        {[emp.departmentName, emp.roleTitle].filter(Boolean).join(' · ') || '—'}
                      </Typography>
                    </Box>
                    <StatusChip status={emp.status} />
                  </Box>
                </Box>
              ))
            )}
          </Panel>
        </Grid>

        {/* ----------------------------------------- Pending Leave Requests */}
        <Grid item xs={12} md={6}>
          <Panel title="Pending Leave Requests">
            {loading ? (
              <ListSkeleton />
            ) : pendingLeaveRequests.length === 0 ? (
              <EmptyRow message="No pending leave requests." />
            ) : (
              pendingLeaveRequests.map((leave, i) => (
                <Box key={leave.leaveId}>
                  {i > 0 && <Divider />}
                  <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.5, py: 1.2 }}>
                    <Box sx={{ flex: 1, minWidth: 0 }}>
                      <Typography fontSize={13} fontWeight={600} noWrap>{leave.employeeName}</Typography>
                      <Typography fontSize={11.5} color="text.secondary" noWrap>{leave.leaveType}</Typography>
                      <Typography fontSize={11} color="text.secondary" noWrap>
                        {formatDay(leave.fromDate)} → {formatDay(leave.toDate)}
                      </Typography>
                    </Box>
                    <Chip
                      size="small"
                      label="Pending"
                      sx={{ height: 22, fontSize: 11, fontWeight: 600, color: '#8a5300', bgcolor: '#fdf0dc' }}
                    />
                  </Box>
                </Box>
              ))
            )}
          </Panel>
        </Grid>
      </Grid>

      {/* ---------------------------------------------------- Recruitment */}
      <Typography variant="subtitle1" fontWeight={700} sx={{ mt: 3, mb: 1.5 }}>Recruitment</Typography>
      <Grid container spacing={2}>
        {[
          { label: 'Open Jobs', value: recruitment?.openJobs ?? 0 },
          { label: 'Total Applicants', value: recruitment?.totalApplicants ?? 0 },
          { label: 'Interviews Scheduled', value: recruitment?.interviewsScheduled ?? 0 },
          { label: 'Offers Sent', value: recruitment?.offersSent ?? 0 },
          { label: 'Hired', value: recruitment?.hired ?? 0 }
        ].map((card) => (
          <Grid item xs={12} sm={6} md={2.4} key={card.label}>
            <Paper sx={{ p: 2.5, borderRadius: 2, borderTop: '3px solid #5b8def' }} elevation={0} variant="outlined">
              <Typography variant="body2" color="text.secondary">{card.label}</Typography>
              <Typography variant="h4" fontWeight={700} sx={{ my: 0.5 }}>
                {loading ? <Skeleton width={40} height={40} /> : card.value}
              </Typography>
            </Paper>
          </Grid>
        ))}
      </Grid>
    </Box>
  )
}
