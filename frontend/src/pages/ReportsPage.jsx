import { useEffect, useState } from 'react'
import { Box, Typography, Grid, Paper, Skeleton, Alert } from '@mui/material'
import { getReportsSummary } from '../api/reportsApi'

function BarChart({ data }) {
  const max = Math.max(...data.map((d) => d.value), 1)
  return (
    <Box sx={{ display: 'flex', alignItems: 'flex-end', gap: 2, height: 160, px: 1 }}>
      {data.map((d) => (
        <Box key={d.label} sx={{ flex: 1, display: 'flex', flexDirection: 'column', alignItems: 'center' }}>
          <Box
            sx={{
              width: '60%',
              height: `${(d.value / max) * 120}px`,
              bgcolor: '#5b8def',
              borderRadius: '3px 3px 0 0',
              transition: 'height 0.3s',
            }}
          />
          <Typography fontSize={11} color="text.secondary" sx={{ mt: 1 }}>{d.label}</Typography>
        </Box>
      ))}
    </Box>
  )
}

const inr = (n) => `₹${Number(n ?? 0).toLocaleString('en-IN', { maximumFractionDigits: 0 })}`

export default function ReportsPage() {
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  // Everything below is recomputed from the employees/attendance tables on each load,
  // so employee changes are reflected here with no extra wiring.
  useEffect(() => {
    let cancelled = false
    getReportsSummary()
      .then(({ data: payload }) => { if (!cancelled) setData(payload) })
      .catch(() => { if (!cancelled) setError('Could not load reports data') })
      .finally(() => { if (!cancelled) setLoading(false) })
    return () => { cancelled = true }
  }, [])

  const StatCard = ({ label, value, sub, color }) => (
    <Paper sx={{ p: 2.5, borderRadius: 2, borderTop: `3px solid ${color || '#2f4a3c'}` }} elevation={0} variant="outlined">
      <Typography variant="body2" color="text.secondary">{label}</Typography>
      <Typography variant="h4" fontWeight={700} sx={{ my: 0.5 }}>
        {loading ? <Skeleton width={48} height={40} /> : value}
      </Typography>
      <Typography variant="caption" color="text.secondary">{sub}</Typography>
    </Paper>
  )

  const Figure = ({ label, value, color }) => (
    <Grid item xs={6}>
      <Typography fontSize={12} color="text.secondary">{label}</Typography>
      <Typography variant="h5" fontWeight={700} color={color}>
        {loading ? <Skeleton width={70} height={32} /> : value}
      </Typography>
    </Grid>
  )

  // Average attendance = present today as a share of the active headcount.
  const avgAttendance = data && data.totalHeadcount > 0
    ? `${Math.round((data.presentToday / data.totalHeadcount) * 100)}%`
    : '0%'

  return (
    <Box>
      <Typography variant="h5" fontWeight={700}>Reports &amp; Analytics</Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
        Workforce insights and trends
      </Typography>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

      <Grid container spacing={2} sx={{ mb: 2 }}>
        <Grid item xs={12} sm={6} md={3}>
          <StatCard label="Total Headcount" value={data?.totalHeadcount ?? 0} sub="Active staff" />
        </Grid>
        <Grid item xs={12} sm={6} md={3}>
          <StatCard label="Present Today" value={data?.presentToday ?? 0} sub="Marked present" color="#2e7d32" />
        </Grid>
        <Grid item xs={12} sm={6} md={3}>
          <StatCard label="Avg Attendance" value={avgAttendance} sub="Of active staff today" color="#1565c0" />
        </Grid>
        <Grid item xs={12} sm={6} md={3}>
          <StatCard label="Absent Today" value={data?.absentToday ?? 0} sub="Marked absent" color="#c0392b" />
        </Grid>
      </Grid>

      <Grid container spacing={2} sx={{ mb: 2 }}>
        <Grid item xs={12} md={6}>
          <Paper sx={{ p: 2.5, borderRadius: 2 }} elevation={0} variant="outlined">
            <Typography fontWeight={700} sx={{ mb: 2 }}>Monthly Attendance Trend</Typography>
            {loading
              ? <Skeleton variant="rectangular" height={160} />
              : <BarChart data={data?.monthlyAttendanceTrend ?? []} />}
          </Paper>
        </Grid>
        <Grid item xs={12} md={6}>
          <Paper sx={{ p: 2.5, borderRadius: 2 }} elevation={0} variant="outlined">
            <Typography fontWeight={700} sx={{ mb: 2 }}>Department Headcount</Typography>
            {loading
              ? <Skeleton variant="rectangular" height={160} />
              : <BarChart data={data?.departmentHeadcount ?? []} />}
          </Paper>
        </Grid>
      </Grid>

      <Grid container spacing={2}>
        <Grid item xs={12} md={6}>
          <Paper sx={{ p: 2.5, borderRadius: 2 }} elevation={0} variant="outlined">
            <Typography fontWeight={700} sx={{ mb: 2 }}>Attendance Summary</Typography>
            <Grid container spacing={2}>
              <Figure label="PRESENT TODAY" value={data?.presentToday ?? 0} color="#2e7d32" />
              <Figure label="ABSENT TODAY" value={data?.absentToday ?? 0} color="#c0392b" />
              <Figure label="TOTAL RECORDS" value={data?.totalAttendanceRecords ?? 0} />
            </Grid>
          </Paper>
        </Grid>
        <Grid item xs={12} md={6}>
          <Paper sx={{ p: 2.5, borderRadius: 2 }} elevation={0} variant="outlined">
            <Typography fontWeight={700} sx={{ mb: 2 }}>Salary Report</Typography>
            <Grid container spacing={2}>
              <Figure label="TOTAL GROSS" value={inr(data?.totalGross)} />
              <Figure label="TOTAL NET" value={inr(data?.totalNet)} />
              <Figure label="EMPLOYEES" value={data?.payrollEmployeeCount ?? 0} />
            </Grid>
          </Paper>
        </Grid>
      </Grid>
    </Box>
  )
}
