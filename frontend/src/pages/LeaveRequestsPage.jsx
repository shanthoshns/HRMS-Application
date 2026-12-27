import { useCallback, useEffect, useState } from 'react'
import {
  Box, Typography, Table, TableHead, TableRow, TableCell, TableBody, Chip, Button,
  ToggleButtonGroup, ToggleButton, CircularProgress, Snackbar, Alert
} from '@mui/material'
import {
  getLeaveRequests, getLeaveStats, approveLeaveRequest, rejectLeaveRequest
} from '../api/leaveRequestApi'

const FILTERS = [
  { label: 'All', value: 'ALL' },
  { label: 'Pending', value: 'PENDING' },
  { label: 'Approved', value: 'APPROVED' },
  { label: 'Rejected', value: 'REJECTED' }
]

// Safe status → style map: colours are only ever used inside sx, never as a color prop.
const STATUS_STYLES = {
  PENDING: { label: 'Pending', bgcolor: '#fff3e0', color: '#a05a00' },
  APPROVED: { label: 'Approved', bgcolor: '#eef2ee', color: '#2f4a3c' },
  APPROVED_BY_TL: { label: 'Moved to You', bgcolor: '#e8eef7', color: '#1565c0' },
  REJECTED: { label: 'Rejected', bgcolor: '#fdecea', color: '#c0392b' }
}
const DEFAULT_STYLE = { label: 'Unknown', bgcolor: '#f0f0f0', color: '#666' }
const styleFor = (s) => (s && STATUS_STYLES[s]) ? STATUS_STYLES[s] : { ...DEFAULT_STYLE, label: s || 'Unknown' }

function fmtDate(iso) {
  if (!iso) return '—'
  const d = new Date(iso)
  return Number.isNaN(d.getTime()) ? iso : d.toLocaleDateString('en-GB')
}

export default function LeaveRequestsPage() {
  const [requests, setRequests] = useState([])
  const [stats, setStats] = useState({ total: 0, inReview: 0, approved: 0, rejected: 0 })
  const [filter, setFilter] = useState('ALL')
  const [loading, setLoading] = useState(true)
  const [busyId, setBusyId] = useState(null)
  const [snackbar, setSnackbar] = useState({ open: false, message: '', severity: 'success' })
  const notify = (message, severity = 'error') => setSnackbar({ open: true, message, severity })

  const loadStats = useCallback(async () => {
    try { const { data } = await getLeaveStats(); setStats(data) } catch { /* non-critical */ }
  }, [])

  const loadRequests = useCallback(async () => {
    setLoading(true)
    try {
      const { data } = await getLeaveRequests(filter)
      setRequests(data)
    } catch {
      notify('Failed to load leave requests')
    } finally {
      setLoading(false)
    }
  }, [filter])

  useEffect(() => { loadRequests() }, [loadRequests])
  useEffect(() => { loadStats() }, [loadStats])

  const decide = async (id, decision) => {
    setBusyId(id)
    try {
      const fn = decision === 'APPROVE' ? approveLeaveRequest : rejectLeaveRequest
      await fn(id)
      notify(decision === 'APPROVE' ? 'Leave approved' : 'Leave rejected', 'success')
      await Promise.all([loadRequests(), loadStats()])
    } catch (err) {
      notify(err.response?.data?.message || 'Could not process the request')
    } finally {
      setBusyId(null)
    }
  }

  // HR acts on leaves that are still open: brand-new ones (PENDING) and long ones a team
  // lead forwarded (APPROVED_BY_TL). Both need HR's final Approve/Reject.
  const isPending = (s) => s === 'PENDING' || s === 'APPROVED_BY_TL'

  return (
    <Box>
      <Typography variant="h5" fontWeight={700}>Leave Requests</Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
        Approve or reject employee leave
      </Typography>

      <Box sx={{ bgcolor: '#fff', borderRadius: 2, p: 2.5 }}>
        <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 2, flexWrap: 'wrap', gap: 1 }}>
          <Typography fontWeight={700}>
            All Requests
            <Typography component="span" color="text.secondary" fontSize={13} sx={{ ml: 1 }}>
              ({stats.total} total · {stats.inReview} pending · {stats.approved} approved · {stats.rejected} rejected)
            </Typography>
          </Typography>
          <ToggleButtonGroup size="small" value={filter} exclusive onChange={(e, v) => v && setFilter(v)}>
            {FILTERS.map((f) => <ToggleButton key={f.value} value={f.value}>{f.label}</ToggleButton>)}
          </ToggleButtonGroup>
        </Box>

        <Table>
          <TableHead>
            <TableRow>
              {['EMPLOYEE', 'TYPE', 'FROM', 'TO', 'REASON', 'STATUS', 'ACTIONS'].map((h) => (
                <TableCell key={h} sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>{h}</TableCell>
              ))}
            </TableRow>
          </TableHead>
          <TableBody>
            {loading && (
              <TableRow><TableCell colSpan={7} align="center" sx={{ py: 4 }}><CircularProgress size={24} /></TableCell></TableRow>
            )}
            {!loading && requests.length === 0 && (
              <TableRow><TableCell colSpan={7} align="center" sx={{ py: 5, color: '#999' }}>No leave requests found.</TableCell></TableRow>
            )}
            {!loading && requests.map((r) => {
              const style = styleFor(r.status)
              return (
                <TableRow key={r.leaveId} hover>
                  <TableCell>
                    <Typography fontSize={14} fontWeight={600}>{r.employeeName}</Typography>
                    {r.department && <Typography fontSize={12} color="text.secondary">{r.department}</Typography>}
                  </TableCell>
                  <TableCell><Chip size="small" label={r.leaveType || '—'} variant="outlined" /></TableCell>
                  <TableCell>{fmtDate(r.fromDate)}</TableCell>
                  <TableCell>{fmtDate(r.toDate)}</TableCell>
                  <TableCell>{r.reason || '—'}</TableCell>
                  <TableCell><Chip size="small" label={style.label} sx={{ fontWeight: 600, bgcolor: style.bgcolor, color: style.color }} /></TableCell>
                  <TableCell>
                    {isPending(r.status) ? (
                      <>
                        <Button size="small" variant="contained" sx={{ mr: 1, bgcolor: '#2f4a3c' }}
                          disabled={busyId === r.leaveId} onClick={() => decide(r.leaveId, 'APPROVE')}>Approve</Button>
                        <Button size="small" variant="contained" color="error"
                          disabled={busyId === r.leaveId} onClick={() => decide(r.leaveId, 'REJECT')}>Reject</Button>
                      </>
                    ) : (
                      <Typography fontSize={12} color="text.secondary">
                        {r.reviewedByName ? `by ${r.reviewedByName}` : 'Processed'}
                      </Typography>
                    )}
                  </TableCell>
                </TableRow>
              )
            })}
          </TableBody>
        </Table>
      </Box>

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
