import { useCallback, useEffect, useState } from 'react'
import {
  Box, Typography, Table, TableHead, TableRow, TableCell, TableBody, Chip, Button,
  CircularProgress, Snackbar, Alert, Tooltip
} from '@mui/material'
import {
  getTeamLeaves, approveTeamLeave, rejectTeamLeave, moveLeaveToHr
} from '../../api/teamLeadApi'

// Colours live only in sx, never on a `color` prop, and every branch has a fallback.
const STATUS_STYLE = {
  PENDING: { label: 'Pending', bgcolor: '#fff3e0', color: '#a05a00' },
  APPROVED: { label: 'Approved', bgcolor: '#e6f4ea', color: '#2f4a3c' },
  APPROVED_BY_TL: { label: 'With HR', bgcolor: '#e8eef7', color: '#1565c0' },
  REJECTED: { label: 'Rejected', bgcolor: '#fdecea', color: '#c0392b' }
}
const styleFor = (s) => STATUS_STYLE[s] || { label: s || 'Unknown', bgcolor: '#f0f0f0', color: '#666' }

const fmt = (iso) => {
  if (!iso) return '—'
  const d = new Date(iso)
  return Number.isNaN(d.getTime()) ? iso : d.toLocaleDateString('en-GB')
}

export default function TlLeaveRequestsPage() {
  const [rows, setRows] = useState([])
  const [loading, setLoading] = useState(true)
  const [busyId, setBusyId] = useState(null)
  const [snackbar, setSnackbar] = useState({ open: false, message: '', severity: 'success' })
  const notify = (message, severity = 'error') => setSnackbar({ open: true, message, severity })

  const load = useCallback(async () => {
    setLoading(true)
    try {
      const { data } = await getTeamLeaves()
      setRows(data)
    } catch (err) {
      notify(err.response?.data?.message || 'Could not load team leave requests')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => { load() }, [load])

  const act = async (id, kind) => {
    setBusyId(id)
    try {
      const fn = kind === 'APPROVE' ? approveTeamLeave
        : kind === 'REJECT' ? rejectTeamLeave : moveLeaveToHr
      await fn(id)
      notify(
        kind === 'APPROVE' ? 'Leave approved'
          : kind === 'REJECT' ? 'Leave rejected'
          : 'Sent to HR for final approval',
        'success'
      )
      await load()
    } catch (err) {
      notify(err.response?.data?.message || 'Could not process the request')
    } finally {
      setBusyId(null)
    }
  }

  return (
    <Box>
      <Typography variant="h5" fontWeight={700}>Leave Requests</Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
        Approve or reject your team's leave
      </Typography>

      <Box sx={{ bgcolor: '#fff', borderRadius: 2, p: 2.5 }}>
        <Typography fontWeight={700} sx={{ mb: 2 }}>All Requests</Typography>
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
            {!loading && rows.length === 0 && (
              <TableRow>
                <TableCell colSpan={7} align="center" sx={{ py: 5, color: '#999' }}>
                  No leave requests from your team.
                </TableCell>
              </TableRow>
            )}
            {!loading && rows.map((r) => {
              const st = styleFor(r.status)
              const pending = r.status === 'PENDING'
              const busy = busyId === r.leaveId
              return (
                <TableRow key={r.leaveId} hover>
                  <TableCell>{r.employeeName}</TableCell>
                  <TableCell><Chip size="small" label={r.leaveType || '—'} variant="outlined" /></TableCell>
                  <TableCell>{fmt(r.fromDate)}</TableCell>
                  <TableCell>{fmt(r.toDate)}</TableCell>
                  <TableCell>{r.reason || '—'}</TableCell>
                  <TableCell>
                    <Chip size="small" label={st.label}
                          sx={{ fontWeight: 600, bgcolor: st.bgcolor, color: st.color }} />
                  </TableCell>
                  <TableCell>
                    {pending ? (
                      <Box sx={{ display: 'flex', gap: 1 }}>
                        {/* Leaves of 5+ days must go to HR — the lead can only forward them.
                            Shorter leaves the lead approves or rejects directly. */}
                        {(r.days || 0) >= 5 ? (
                          <Tooltip title="This leave is 5+ days — send it to HR to decide">
                            <span>
                              <Button size="small" variant="contained" disabled={busy}
                                      sx={{ bgcolor: '#2f4a3c' }} onClick={() => act(r.leaveId, 'MOVE')}>
                                Move to HR
                              </Button>
                            </span>
                          </Tooltip>
                        ) : (
                          <>
                            <Button size="small" variant="contained" disabled={busy}
                                    sx={{ bgcolor: '#2f4a3c' }} onClick={() => act(r.leaveId, 'APPROVE')}>
                              Approve
                            </Button>
                            <Button size="small" variant="contained" color="error" disabled={busy}
                                    onClick={() => act(r.leaveId, 'REJECT')}>
                              Reject
                            </Button>
                          </>
                        )}
                      </Box>
                    ) : (
                      <Typography fontSize={12} color="text.secondary">
                        {r.status === 'APPROVED_BY_TL' ? 'Awaiting HR' : 'Done'}
                        {r.reviewedByName ? ` · by ${r.reviewedByName}` : ''}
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
