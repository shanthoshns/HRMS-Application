import { useCallback, useEffect, useState } from 'react'
import {
  Box, Typography, Paper, Avatar, Chip, Button, TextField, CircularProgress,
  Snackbar, Alert, Grid, Tooltip
} from '@mui/material'
import { getTimesheets, approveTimesheet, rejectTimesheet } from '../../api/teamLeadApi'

const DAYS = ['MON', 'TUE', 'WED', 'THU', 'FRI', 'SAT', 'SUN']

const initials = (n) => (n ? n.trim().split(/\s+/).slice(0, 2).map((p) => p[0]).join('').toUpperCase() : '?')
const AVATAR_COLORS = ['#5b8def', '#8e5bef', '#e05b5b', '#2f8f5b', '#e0955b', '#2fa8a8']
const colorFor = (id) => AVATAR_COLORS[(Number(id) || 0) % AVATAR_COLORS.length]

// sx-only colours with a fallback, so an unexpected status can never crash the page.
const STATUS_STYLE = {
  PENDING: { label: 'Pending', bgcolor: '#fff3e0', color: '#a05a00' },
  APPROVED: { label: 'Approved', bgcolor: '#e6f4ea', color: '#2f4a3c' },
  REJECTED: { label: 'Rejected', bgcolor: '#fdecea', color: '#c0392b' }
}
const styleFor = (s) => STATUS_STYLE[s] || { label: s || 'Unknown', bgcolor: '#f0f0f0', color: '#666' }

/** Monday of the week containing the given date, as yyyy-mm-dd. */
function mondayOf(d) {
  const date = new Date(d)
  const day = (date.getDay() + 6) % 7          // Mon=0 … Sun=6
  date.setDate(date.getDate() - day)
  return date.toLocaleDateString('en-CA')
}

const fmtRange = (start, end) => {
  if (!start || !end) return ''
  const f = (s) => new Date(`${s}T00:00:00`).toLocaleDateString('en-GB', { day: '2-digit', month: 'short' })
  return `${f(start)} – ${f(end)}`
}

export default function TlTimesheetsPage() {
  const [weekDate, setWeekDate] = useState(() => mondayOf(new Date()))
  const [data, setData] = useState({ rows: [], weekStart: null, weekEnd: null })
  const [loading, setLoading] = useState(true)
  const [busyId, setBusyId] = useState(null)
  const [snackbar, setSnackbar] = useState({ open: false, message: '', severity: 'success' })
  const notify = (message, severity = 'error') => setSnackbar({ open: true, message, severity })

  const load = useCallback(async () => {
    setLoading(true)
    try {
      const { data: d } = await getTimesheets(weekDate)
      setData(d)
    } catch (err) {
      notify(err.response?.data?.message || 'Could not load timesheets')
    } finally {
      setLoading(false)
    }
  }, [weekDate])

  useEffect(() => { load() }, [load])

  const decide = async (row, approve) => {
    setBusyId(row.employeeId)
    try {
      const fn = approve ? approveTimesheet : rejectTimesheet
      await fn(row.employeeId, weekDate)
      notify(approve ? 'Timesheet approved' : 'Timesheet rejected', 'success')
      await load()
    } catch (err) {
      notify(err.response?.data?.message || 'Could not update the timesheet')
    } finally {
      setBusyId(null)
    }
  }

  const shiftWeek = (deltaDays) => {
    const d = new Date(`${weekDate}T00:00:00`)
    d.setDate(d.getDate() + deltaDays)
    setWeekDate(mondayOf(d))
  }

  return (
    <Box>
      <Typography variant="h5" fontWeight={700}>Timesheets</Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
        Weekly hours from check-in / check-out — review and approve
      </Typography>

      <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.5, mb: 2, flexWrap: 'wrap' }}>
        <Button size="small" variant="outlined" onClick={() => shiftWeek(-7)}>← Previous</Button>
        <TextField
          size="small" type="date" label="Week of" InputLabelProps={{ shrink: true }}
          value={weekDate} onChange={(e) => setWeekDate(mondayOf(e.target.value))}
        />
        <Button size="small" variant="outlined" onClick={() => shiftWeek(7)}>Next →</Button>
        {data.weekStart && (
          <Typography fontSize={13} color="text.secondary">
            Week: {fmtRange(data.weekStart, data.weekEnd)}
          </Typography>
        )}
      </Box>

      {loading && <Box sx={{ display: 'flex', justifyContent: 'center', py: 5 }}><CircularProgress size={26} /></Box>}

      {!loading && (data.rows || []).length === 0 && (
        <Paper variant="outlined" elevation={0} sx={{ p: 5, borderRadius: 2, textAlign: 'center' }}>
          <Typography color="text.secondary">
            No team members yet — ask HR to assign people to you first.
          </Typography>
        </Paper>
      )}

      {!loading && (data.rows || []).map((row) => {
        const st = styleFor(row.status)
        const pending = row.status === 'PENDING'
        const busy = busyId === row.employeeId
        return (
          <Paper key={row.employeeId} variant="outlined" elevation={0}
                 sx={{ p: 2.5, borderRadius: 2, mb: 1.5 }}>
            <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.5, mb: 1.5, flexWrap: 'wrap' }}>
              <Avatar sx={{ width: 34, height: 34, fontSize: 12, bgcolor: colorFor(row.employeeId) }}>
                {initials(row.employeeName)}
              </Avatar>
              <Box sx={{ flex: 1, minWidth: 150 }}>
                <Typography fontSize={14} fontWeight={600}>{row.employeeName}</Typography>
                <Typography fontSize={11.5} color="text.secondary">
                  {row.roleTitle || '—'} · Week of {fmtRange(data.weekStart, data.weekEnd)}
                </Typography>
              </Box>
              <Typography fontWeight={700} fontSize={14}>{row.totalHours}h total</Typography>
              <Chip size="small" label={st.label}
                    sx={{ fontWeight: 600, bgcolor: st.bgcolor, color: st.color }} />
              {pending ? (
                <Box sx={{ display: 'flex', gap: 1 }}>
                  <Button size="small" variant="contained" sx={{ bgcolor: '#2f4a3c' }}
                          disabled={busy} onClick={() => decide(row, true)}>Approve</Button>
                  <Button size="small" variant="contained" color="error"
                          disabled={busy} onClick={() => decide(row, false)}>Reject</Button>
                </Box>
              ) : (
                <Tooltip title={row.remarks || ''}>
                  <Typography fontSize={12} color="text.secondary">
                    {row.reviewedByName ? `by ${row.reviewedByName}` : 'Reviewed'}
                  </Typography>
                </Tooltip>
              )}
            </Box>

            <Grid container spacing={1}>
              {DAYS.map((d, i) => {
                const h = row.dailyHours?.[i] ?? 0
                return (
                  <Grid item xs={12 / 7} key={d} sx={{ minWidth: 62 }}>
                    <Typography fontSize={10.5} color="text.secondary">{d}</Typography>
                    <Typography fontSize={14} fontWeight={600}
                                sx={{ color: h > 0 ? '#1565c0' : '#bbb' }}>
                      {h}h
                    </Typography>
                  </Grid>
                )
              })}
            </Grid>
          </Paper>
        )
      })}

      <Snackbar open={snackbar.open} autoHideDuration={3500}
                onClose={() => setSnackbar({ ...snackbar, open: false })}
                anchorOrigin={{ vertical: 'top', horizontal: 'right' }}>
        <Alert severity={snackbar.severity} onClose={() => setSnackbar({ ...snackbar, open: false })}>
          {snackbar.message}
        </Alert>
      </Snackbar>
    </Box>
  )
}
