import { useCallback, useEffect, useMemo, useState } from 'react'
import {
  Box, Typography, Button, Table, TableHead, TableRow, TableCell, TableBody,
  Avatar, Chip, Select, MenuItem, Dialog, DialogTitle, DialogContent, DialogActions,
  CircularProgress, Snackbar, Alert, TextField, Grid, Paper, TablePagination
} from '@mui/material'
import {
  getMyAttendance, checkIn as apiCheckIn, checkOut as apiCheckOut,
  getDailyAttendance, markAttendance, getAttendanceLog, getAttendanceSummary
} from '../api/attendanceApi'
import { getEmployeeLookup } from '../api/employeeApi'
import { refreshDashboard } from '../hooks/useDashboard'
import { useAuth } from '../context/AuthContext'
import { isOversight, TEAM_LEAD_ROLES } from '../utils/roles'

const STATUS_OPTIONS = ['PRESENT', 'ABSENT', 'HALF_DAY', 'ON_LEAVE']

const STATUS_STYLES = {
  PRESENT: { bgcolor: '#eef2ee', color: '#2f4a3c' },
  ABSENT: { bgcolor: '#fdecea', color: '#c0392b' },
  HALF_DAY: { bgcolor: '#fff3e0', color: '#a05a00' },
  ON_LEAVE: { bgcolor: '#e8eef7', color: '#1565c0' }
}

const label = (status) =>
  status ? status.replace('_', ' ').toLowerCase().replace(/^./, (c) => c.toUpperCase()) : '—'

/** "09:15:00" -> "09:15" */
const hhmm = (time) => (time ? String(time).slice(0, 5) : '—')

const todayIso = () => new Date().toLocaleDateString('en-CA')  // en-CA gives YYYY-MM-DD in local time

export default function AttendancePage() {
  const { user } = useAuth()
  // Marking OTHER people present/absent is an HR/Admin action. Team leads and plain
  // employees use this page only for their own check-in / check-out.
  const canMark = isOversight(user)
  // History (summary + team log) is visible to HR/Admin AND to team leads/managers.
  // For a TL the backend automatically scopes it to their own team; HR sees everyone.
  const canView = TEAM_LEAD_ROLES.includes(user?.role)

  const [now, setNow] = useState(new Date())

  // My own check-in / check-out record for today, loaded from the server.
  const [myRecord, setMyRecord] = useState(null)
  const [myError, setMyError] = useState('')
  const [clockBusy, setClockBusy] = useState(false)

  // Daily marking grid.
  const [date, setDate] = useState(todayIso)
  const [roster, setRoster] = useState([])
  const [loadingRoster, setLoadingRoster] = useState(true)
  const [saving, setSaving] = useState(false)
  const [savedDialog, setSavedDialog] = useState(false)

  // Attendance log + history.
  const [employees, setEmployees] = useState([])
  // Default the log to today only — not a running list of every past date. HR/TL can widen
  // the From/To filters below to see history.
  const [logFilters, setLogFilters] = useState({ employeeId: '', from: todayIso(), to: todayIso(), status: '' })
  const [log, setLog] = useState([])
  const [logPage, setLogPage] = useState(0)
  const [logSize, setLogSize] = useState(10)
  const [logTotal, setLogTotal] = useState(0)
  const [loadingLog, setLoadingLog] = useState(true)
  const [summary, setSummary] = useState(null)

  const [snackbar, setSnackbar] = useState({ open: false, message: '', severity: 'error' })

  const notify = (message, severity = 'error') => setSnackbar({ open: true, message, severity })

  useEffect(() => {
    const t = setInterval(() => setNow(new Date()), 1000)
    return () => clearInterval(t)
  }, [])

  // ---------------------------------------------------------- my clock card

  const loadMyRecord = useCallback(async () => {
    try {
      const { data } = await getMyAttendance()
      setMyRecord(data)
      setMyError('')
    } catch (err) {
      // Admin accounts with no employee row can't check in — say so instead of failing silently.
      setMyRecord(null)
      setMyError(err.response?.data?.message || 'Could not load your attendance record')
    }
  }, [])

  useEffect(() => { loadMyRecord() }, [loadMyRecord])

  const handleClock = async (action) => {
    setClockBusy(true)
    try {
      const { data } = action === 'in' ? await apiCheckIn() : await apiCheckOut()
      setMyRecord(data)
      notify(action === 'in' ? 'Checked in' : 'Checked out', 'success')
      // The roster grid is HR/Admin-only — guard it so a team lead or plain user checking in
      // doesn't 403 and show a misleading error. loadLog self-guards (canView) so it's safe.
      if (canMark) await loadRoster()
      await loadLog()
      refreshDashboard()
    } catch (err) {
      notify(err.response?.data?.message || 'Could not record that')
    } finally {
      setClockBusy(false)
    }
  }

  // ------------------------------------------------------------ daily grid

  const loadRoster = useCallback(async () => {
    setLoadingRoster(true)
    try {
      const { data } = await getDailyAttendance(date)
      setRoster(data)
    } catch {
      notify('Failed to load the attendance grid')
    } finally {
      setLoadingRoster(false)
    }
  }, [date])

  useEffect(() => { if (canMark) loadRoster() }, [loadRoster, canMark])

  const setRowStatus = (employeeId, status) => {
    setRoster((rows) => rows.map((r) => (r.employeeId === employeeId ? { ...r, status } : r)))
  }

  const handleSaveAttendance = async () => {
    setSaving(true)
    try {
      const { data } = await markAttendance({
        date,
        entries: roster.map((r) => ({ employeeId: r.employeeId, status: r.status }))
      })
      setRoster(data)
      setSavedDialog(true)
      await loadLog()
      await loadSummary()
      await loadMyRecord()
      refreshDashboard()
    } catch (err) {
      notify(err.response?.data?.message || 'Failed to save attendance')
    } finally {
      setSaving(false)
    }
  }

  // ------------------------------------------------------ log and history

  useEffect(() => {
    getEmployeeLookup()
      .then(({ data }) => setEmployees(data))
      .catch(() => setEmployees([]))
  }, [])

  const loadLog = useCallback(async () => {
    setLoadingLog(true)
    try {
      if (!canView) { setLog([]); setLogTotal(0); return }
      const { data } = await getAttendanceLog({ ...logFilters, page: logPage, size: logSize })
      setLog(data.content)
      setLogTotal(data.totalElements)
    } catch {
      notify('Failed to load the attendance log')
    } finally {
      setLoadingLog(false)
    }
  }, [canView, logFilters, logPage, logSize])

  useEffect(() => { loadLog() }, [loadLog])

  const loadSummary = useCallback(async () => {
    // The summary/table is a read-only oversight view: HR/Admin plus Team Leads/Managers.
    // Plain employees don't get it, so don't even request it (endpoint would 403).
    if (!canView) return
    try {
      // Totals follow the history date filter (defaults to today), not a cumulative range.
      const { data } = await getAttendanceSummary({
        employeeId: logFilters.employeeId,
        from: logFilters.from || undefined,
        to: logFilters.to || undefined
      })
      setSummary(data)
    } catch (err) {
      // Don't silently paint zeros — a failed summary should be visible, not disguised.
      setSummary(null)
      notify(err.response?.data?.message || 'Could not load attendance history')
    }
  }, [canView, logFilters.employeeId, logFilters.from, logFilters.to])

  useEffect(() => { loadSummary() }, [loadSummary])

  const updateFilter = (field) => (e) => {
    setLogFilters((f) => ({ ...f, [field]: e.target.value }))
    setLogPage(0)
  }

  const timeStr = now.toLocaleTimeString('en-GB')
  const dateStr = now.toLocaleDateString('en-GB', { weekday: 'long', day: '2-digit', month: 'long', year: 'numeric' })

  const alreadyIn = Boolean(myRecord?.checkIn)
  const alreadyOut = Boolean(myRecord?.checkOut)

  const unmarkedCount = useMemo(
    () => roster.filter((r) => !r.attendanceId).length,
    [roster]
  )

  return (
    <Box>
      <Typography variant="h5" fontWeight={700}>Attendance</Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
        {canMark
          ? 'Check in / out, mark the team, and review attendance'
          : canView
            ? 'Check in / out and review attendance records'
            : "Check in and out to save today's attendance"}
      </Typography>

      <Box sx={{ bgcolor: '#fff', borderRadius: 2, p: 3 }}>
        {canMark && (
        <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 2, gap: 2, flexWrap: 'wrap' }}>
          <TextField
            size="small"
            type="date"
            label="Date"
            InputLabelProps={{ shrink: true }}
            value={date}
            onChange={(e) => setDate(e.target.value)}
          />
          <Button
            variant="contained"
            sx={{ bgcolor: '#2f4a3c', '&:hover': { bgcolor: '#1f3327' } }}
            onClick={handleSaveAttendance}
            disabled={saving || loadingRoster || roster.length === 0}
          >
            {saving ? 'Saving…' : 'Save Attendance'}
          </Button>
        </Box>
        )}

        {/* -------------------------------------------------- clock panel */}
        <Box sx={{ bgcolor: '#2f4a3c', color: '#fff', borderRadius: 2, p: 3, textAlign: 'center', mb: 3 }}>
          <Typography variant="h3" fontWeight={700}>{timeStr}</Typography>
          <Typography variant="body2" sx={{ opacity: 0.8, mb: 2 }}>{dateStr}</Typography>
          <Box sx={{ display: 'flex', justifyContent: 'center', gap: 2, mb: 1 }}>
            <Button
              variant="contained"
              sx={{ bgcolor: '#fff', color: '#2f4a3c', '&:hover': { bgcolor: '#eee' } }}
              onClick={() => handleClock('in')}
              disabled={clockBusy || alreadyIn || Boolean(myError)}
            >
              ✓ Check In
            </Button>
            <Button
              variant="outlined"
              sx={{ borderColor: '#fff', color: '#fff' }}
              onClick={() => handleClock('out')}
              disabled={clockBusy || !alreadyIn || alreadyOut || Boolean(myError)}
            >
              ✕ Check Out
            </Button>
          </Box>
          <Typography variant="caption" sx={{ opacity: 0.85, display: 'block' }}>
            Checked in at {hhmm(myRecord?.checkIn)} · Checked out at {hhmm(myRecord?.checkOut)}
            {myRecord?.workedHours ? ` · ${myRecord.workedHours} worked` : ''}
          </Typography>
          {myError && (
            <Typography variant="caption" sx={{ opacity: 0.9, display: 'block', mt: 1 }}>
              {myError}
            </Typography>
          )}
        </Box>

        {canMark && (<>
        {/* ------------------------------------------------- marking grid */}
        <Box sx={{ display: 'flex', alignItems: 'baseline', gap: 1.5, mb: 1.5 }}>
          <Typography fontWeight={700}>Mark Attendance</Typography>
          {!loadingRoster && (
            <Typography variant="caption" color="text.secondary">
              {unmarkedCount === 0
                ? 'All employees marked for this date'
                : `${unmarkedCount} not yet marked`}
            </Typography>
          )}
        </Box>

        {loadingRoster && (
          <Box sx={{ display: 'flex', justifyContent: 'center', py: 3 }}>
            <CircularProgress size={24} />
          </Box>
        )}
        {!loadingRoster && roster.length === 0 && (
          <Typography color="text.secondary" sx={{ py: 3 }}>
            No employees to mark. Add employees from the Employees screen.
          </Typography>
        )}
        <Box sx={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(240px, 1fr))', gap: 2, mb: 3 }}>
          {roster.map((r) => (
            <Box
              key={r.employeeId}
              sx={{
                display: 'flex', alignItems: 'center', gap: 1.5, p: 1.5, borderRadius: 2,
                border: '1px solid', borderColor: r.attendanceId ? '#dfe7e1' : '#eee',
                bgcolor: r.attendanceId ? '#fbfdfb' : '#fff'
              }}
            >
              <Avatar sx={{ width: 32, height: 32, bgcolor: '#e0e0e0', color: '#555', fontSize: 13 }}>
                {r.employeeName?.[0]?.toUpperCase()}
              </Avatar>
              <Box sx={{ flex: 1, minWidth: 0 }}>
                <Typography fontSize={14} fontWeight={600} noWrap>{r.employeeName}</Typography>
                <Typography fontSize={12} color="text.secondary" noWrap>
                  {r.departmentName || '—'}
                  {r.workedHours ? ` · ${r.workedHours}` : ''}
                </Typography>
              </Box>
              <Select
                size="small"
                value={r.status || 'PRESENT'}
                onChange={(e) => setRowStatus(r.employeeId, e.target.value)}
                sx={{ fontSize: 13, minWidth: 118 }}
              >
                {STATUS_OPTIONS.map((s) => (
                  <MenuItem key={s} value={s}>{label(s)}</MenuItem>
                ))}
              </Select>
            </Box>
          ))}
        </Box>

        </>)}

        {/* The summary + full attendance table is a read-only oversight view for HR/Admin
            AND Team Leads/Managers. Marking others (the grid above) stays HR/Admin only. */}
        {canView && (<>
        {/* ---------------------------------------------- history summary */}
        <Typography fontWeight={700} sx={{ mb: 1.5 }}>Attendance Summary · {logFilters.from === logFilters.to ? logFilters.from : `${logFilters.from || '…'} → ${logFilters.to || '…'}`}</Typography>
        <Grid container spacing={2} sx={{ mb: 3 }}>
          {[
            { label: 'PRESENT', value: summary?.presentDays ?? 0, color: '#2e7d32' },
            { label: 'ABSENT', value: summary?.absentDays ?? 0, color: '#c0392b' },
            { label: 'HALF DAYS', value: summary?.halfDays ?? 0, color: '#a05a00' },
            { label: 'ON LEAVE', value: summary?.onLeaveDays ?? 0, color: '#1565c0' },
            { label: 'TOTAL HOURS', value: summary?.totalWorkedHours ?? '0h 0m' },
            { label: 'AVG / DAY', value: summary?.averageWorkedHours ?? '0h 0m' },
            { label: 'ATTENDANCE', value: `${summary?.attendancePercentage ?? 0}%` },
            { label: 'RECORDS', value: summary?.totalRecords ?? 0 }
          ].map((card) => (
            <Grid item xs={6} sm={3} key={card.label}>
              <Paper sx={{ p: 2, borderRadius: 2 }} elevation={0} variant="outlined">
                <Typography fontSize={11} color="text.secondary">{card.label}</Typography>
                <Typography variant="h6" fontWeight={700} sx={{ color: card.color }}>
                  {card.value}
                </Typography>
              </Paper>
            </Grid>
          ))}
        </Grid>

        {/* --------------------------------------------------------- log */}
        <Typography fontWeight={700} sx={{ mb: 1.5 }}>Attendance Log</Typography>
        <Box sx={{ display: 'flex', gap: 2, mb: 2, flexWrap: 'wrap' }}>
          <TextField
            select size="small" label="Employee" sx={{ minWidth: 180 }}
            value={logFilters.employeeId} onChange={updateFilter('employeeId')}
          >
            <MenuItem value="">All employees</MenuItem>
            {employees.map((e) => (
              <MenuItem key={e.employeeId} value={e.employeeId}>{e.fullName}</MenuItem>
            ))}
          </TextField>
          <TextField
            select size="small" label="Status" sx={{ minWidth: 150 }}
            value={logFilters.status} onChange={updateFilter('status')}
          >
            <MenuItem value="">All statuses</MenuItem>
            {STATUS_OPTIONS.map((s) => (
              <MenuItem key={s} value={s}>{label(s)}</MenuItem>
            ))}
          </TextField>
          <TextField
            size="small" type="date" label="From" InputLabelProps={{ shrink: true }}
            value={logFilters.from} onChange={updateFilter('from')}
          />
          <TextField
            size="small" type="date" label="To" InputLabelProps={{ shrink: true }}
            value={logFilters.to} onChange={updateFilter('to')}
          />
        </Box>

        <Table>
          <TableHead>
            <TableRow>
              <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>NAME</TableCell>
              <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>ROLE</TableCell>
              <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>DATE</TableCell>
              <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>STATUS</TableCell>
              <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>CHECK IN</TableCell>
              <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>CHECK OUT</TableCell>
              <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>HOURS</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {loadingLog && (
              <TableRow>
                <TableCell colSpan={7} align="center" sx={{ py: 4 }}>
                  <CircularProgress size={24} />
                </TableCell>
              </TableRow>
            )}
            {!loadingLog && log.length === 0 && (
              <TableRow>
                <TableCell colSpan={7} align="center" sx={{ py: 4, color: '#999' }}>
                  No attendance records for this filter.
                </TableCell>
              </TableRow>
            )}
            {!loadingLog && log.map((row) => (
              <TableRow key={row.attendanceId} hover>
                <TableCell>{row.employeeName}</TableCell>
                <TableCell>{row.roleTitle}</TableCell>
                <TableCell>{row.attendanceDate}</TableCell>
                <TableCell>
                  <Chip
                    size="small"
                    label={label(row.status)}
                    sx={{ ...(STATUS_STYLES[row.status] || {}), fontWeight: 600 }}
                  />
                </TableCell>
                <TableCell>{hhmm(row.checkIn)}</TableCell>
                <TableCell>{hhmm(row.checkOut)}</TableCell>
                <TableCell>{row.workedHours || '—'}</TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>

        <TablePagination
          component="div"
          count={logTotal}
          page={logPage}
          onPageChange={(_, p) => setLogPage(p)}
          rowsPerPage={logSize}
          onRowsPerPageChange={(e) => { setLogSize(parseInt(e.target.value, 10)); setLogPage(0) }}
          rowsPerPageOptions={[5, 10, 25, 50]}
        />
        </>)}
      </Box>

      <Dialog open={savedDialog} onClose={() => setSavedDialog(false)}>
        <DialogTitle>Attendance</DialogTitle>
        <DialogContent>
          <Typography>The Attendance Saved Successfully</Typography>
        </DialogContent>
        <DialogActions sx={{ p: 2 }}>
          <Button variant="contained" sx={{ bgcolor: '#2f4a3c' }} onClick={() => setSavedDialog(false)}>OK</Button>
        </DialogActions>
      </Dialog>

      <Snackbar
        open={snackbar.open}
        autoHideDuration={4000}
        onClose={() => setSnackbar({ ...snackbar, open: false })}
        anchorOrigin={{ vertical: 'top', horizontal: 'right' }}
      >
        <Alert severity={snackbar.severity} onClose={() => setSnackbar({ ...snackbar, open: false })}>
          {snackbar.message}
        </Alert>
      </Snackbar>
    </Box>
  )
}
