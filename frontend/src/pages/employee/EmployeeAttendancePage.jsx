import { useCallback, useEffect, useState } from 'react'
import {
  Box, Typography, Paper, Button, CircularProgress, Alert, Snackbar,
  Table, TableHead, TableRow, TableCell, TableBody, Chip
} from '@mui/material'
import CheckIcon from '@mui/icons-material/CheckOutlined'
import CloseIcon from '@mui/icons-material/CloseOutlined'
import {
  getMyTodayAttendance, checkIn, checkOut, getMyAttendanceLog
} from '../../api/employeeSelfApi'

function fmtDate(iso) {
  if (!iso) return '—'
  const d = new Date(iso)
  return Number.isNaN(d.getTime()) ? '—'
    : d.toLocaleDateString('en-GB', { day: '2-digit', month: '2-digit', year: 'numeric' })
}
const hhmm = (t) => (t ? String(t).slice(0, 5) : '—')

const STATUS_COLOR = {
  PRESENT: { label: 'Present', bg: '#e6f4ea', fg: '#256a3d' },
  ABSENT: { label: 'Absent', bg: '#fdecea', fg: '#b3261e' },
  ON_LEAVE: { label: 'On Leave', bg: '#fff4e5', fg: '#a15c00' },
  HALF_DAY: { label: 'Half Day', bg: '#eef2ff', fg: '#3949ab' }
}

export default function EmployeeAttendancePage() {
  const [now, setNow] = useState(new Date())
  const [today, setToday] = useState(null)
  const [log, setLog] = useState([])
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [snack, setSnack] = useState({ open: false, message: '', severity: 'success' })

  // Live clock
  useEffect(() => {
    const id = setInterval(() => setNow(new Date()), 1000)
    return () => clearInterval(id)
  }, [])

  const loadToday = useCallback(async () => {
    try {
      const { data } = await getMyTodayAttendance()
      setToday(data)
    } catch {
      setToday(null)
    }
  }, [])

  const loadLog = useCallback(async () => {
    try {
      const { data } = await getMyAttendanceLog()
      // /me/attendance/log returns a page or list depending on config; handle both.
      setLog(Array.isArray(data) ? data : (data.content || []))
    } catch (err) {
      setSnack({ open: true, message: err.response?.data?.message || 'Could not load attendance log', severity: 'error' })
    }
  }, [])

  useEffect(() => {
    Promise.all([loadToday(), loadLog()]).finally(() => setLoading(false))
  }, [loadToday, loadLog])

  const doCheckIn = async () => {
    setBusy(true)
    try {
      await checkIn()
      await Promise.all([loadToday(), loadLog()])
      setSnack({ open: true, message: 'Checked in', severity: 'success' })
    } catch (err) {
      setSnack({ open: true, message: err.response?.data?.message || 'Check-in failed', severity: 'error' })
    } finally { setBusy(false) }
  }

  const doCheckOut = async () => {
    setBusy(true)
    try {
      await checkOut()
      await Promise.all([loadToday(), loadLog()])
      setSnack({ open: true, message: 'Checked out', severity: 'success' })
    } catch (err) {
      setSnack({ open: true, message: err.response?.data?.message || 'Check-out failed', severity: 'error' })
    } finally { setBusy(false) }
  }

  const alreadyIn = Boolean(today?.checkIn)
  const alreadyOut = Boolean(today?.checkOut)

  return (
    <Box>
      <Typography variant="h5" fontWeight={700}>My Attendance</Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
        Your check-in / check-out history
      </Typography>

      {/* Clock panel */}
      <Paper elevation={0} sx={{ borderRadius: 2, p: 4, mb: 2, bgcolor: '#2f4a3c', color: '#fff', textAlign: 'center' }}>
        <Typography sx={{ fontSize: 44, fontWeight: 700, letterSpacing: 1 }}>
          {now.toLocaleTimeString('en-GB')}
        </Typography>
        <Typography sx={{ opacity: 0.85, mb: 2 }}>
          {now.toLocaleDateString('en-GB', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' })}
        </Typography>
        <Box sx={{ display: 'flex', gap: 1.5, justifyContent: 'center' }}>
          <Button variant="contained" startIcon={<CheckIcon />} disabled={busy || alreadyIn}
                  onClick={doCheckIn}
                  sx={{ bgcolor: '#456e58', '&:hover': { bgcolor: '#3a5d4a' } }}>
            Check In
          </Button>
          <Button variant="outlined" startIcon={<CloseIcon />} disabled={busy || !alreadyIn || alreadyOut}
                  onClick={doCheckOut}
                  sx={{ color: '#fff', borderColor: 'rgba(255,255,255,0.6)' }}>
            Check Out
          </Button>
        </Box>
        {(alreadyIn || alreadyOut) && (
          <Typography sx={{ opacity: 0.85, mt: 1.5, fontSize: 13 }}>
            Checked in at {hhmm(today?.checkIn)}
            {alreadyOut ? ` · Checked out at ${hhmm(today?.checkOut)}` : ''}
          </Typography>
        )}
      </Paper>

      {/* Log table */}
      <Paper variant="outlined" elevation={0} sx={{ borderRadius: 2, p: 2.5 }}>
        <Typography fontWeight={700} sx={{ mb: 1.5 }}>My Attendance Log</Typography>
        {loading ? (
          <Box sx={{ display: 'flex', justifyContent: 'center', py: 4 }}><CircularProgress size={22} /></Box>
        ) : log.length === 0 ? (
          <Typography color="text.secondary" sx={{ py: 3, textAlign: 'center' }}>
            No attendance records yet.
          </Typography>
        ) : (
          <Table size="small">
            <TableHead>
              <TableRow>
                <TableCell>DATE</TableCell>
                <TableCell>STATUS</TableCell>
                <TableCell>CHECK IN</TableCell>
                <TableCell>CHECK OUT</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {log.map((r) => {
                const sc = STATUS_COLOR[r.status] || { label: r.status, bg: '#eee', fg: '#555' }
                return (
                  <TableRow key={r.attendanceId}>
                    <TableCell>{fmtDate(r.attendanceDate)}</TableCell>
                    <TableCell>
                      <Chip size="small" label={sc.label}
                            sx={{ bgcolor: sc.bg, color: sc.fg, fontWeight: 600 }} />
                    </TableCell>
                    <TableCell>{hhmm(r.checkIn)}</TableCell>
                    <TableCell>{hhmm(r.checkOut)}</TableCell>
                  </TableRow>
                )
              })}
            </TableBody>
          </Table>
        )}
      </Paper>

      <Snackbar open={snack.open} autoHideDuration={3000}
                onClose={() => setSnack({ ...snack, open: false })}>
        <Alert severity={snack.severity} onClose={() => setSnack({ ...snack, open: false })}>
          {snack.message}
        </Alert>
      </Snackbar>
    </Box>
  )
}
