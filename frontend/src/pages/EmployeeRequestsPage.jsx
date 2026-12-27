import { useCallback, useEffect, useState } from 'react'
import {
  Box, Typography, Grid, Paper, Table, TableHead, TableRow, TableCell, TableBody,
  Chip, Button, ToggleButtonGroup, ToggleButton, Dialog, DialogTitle, DialogContent,
  DialogActions, TextField, CircularProgress, Snackbar, Alert, Divider
} from '@mui/material'
import {
  getEmployeeRequests, getEmployeeRequestStats, getEmployeeRequest,
  approveEmployeeRequest, rejectEmployeeRequest
} from '../api/employeeRequestApi'

const FILTERS = [
  { label: 'All', value: 'ALL' },
  { label: 'In Review', value: 'IN_REVIEW' },
  { label: 'Approved', value: 'APPROVED' },
  { label: 'Rejected', value: 'REJECTED' }
]

const statusLabel = (s) => ({
  IN_REVIEW: 'In Review', APPROVED: 'Approved', REJECTED: 'Rejected'
}[s] || s)

const statusChip = (s) => ({
  IN_REVIEW: { bgcolor: '#fff3e0', color: '#a05a00' },
  APPROVED: { bgcolor: '#eef2ee', color: '#2f4a3c' },
  REJECTED: { bgcolor: '#fdecea', color: '#c0392b' }
}[s] || { bgcolor: '#f0f0f0', color: '#666' })

const priorityColor = (p) => ({
  HIGH: { color: '#c0392b' }, MEDIUM: { color: '#a05a00' }, LOW: { color: '#2e7d32' }
}[p] || { color: '#666' })

const prettyPriority = (p) => (p ? p.charAt(0) + p.slice(1).toLowerCase() : '')

function dateTime(iso) {
  if (!iso) return '—'
  const d = new Date(iso)
  return Number.isNaN(d.getTime()) ? '—'
    : d.toLocaleString('en-GB', { day: '2-digit', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' })
}

export default function EmployeeRequestsPage() {
  const [requests, setRequests] = useState([])
  const [stats, setStats] = useState({ total: 0, inReview: 0, approved: 0, rejected: 0 })
  const [filter, setFilter] = useState('ALL')
  const [loading, setLoading] = useState(true)

  const [detail, setDetail] = useState(null)          // full request in the dialog
  const [detailLoading, setDetailLoading] = useState(false)
  const [processing, setProcessing] = useState(false) // approve/reject in flight
  const [remarks, setRemarks] = useState('')

  const [snackbar, setSnackbar] = useState({ open: false, message: '', severity: 'success' })
  const notify = (message, severity = 'error') => setSnackbar({ open: true, message, severity })

  const loadStats = useCallback(async () => {
    try {
      const { data } = await getEmployeeRequestStats()
      setStats(data)
    } catch { /* non-critical */ }
  }, [])

  const loadRequests = useCallback(async () => {
    setLoading(true)
    try {
      const { data } = await getEmployeeRequests(filter)
      setRequests(data)
    } catch {
      notify('Failed to load employee requests')
    } finally {
      setLoading(false)
    }
  }, [filter])

  useEffect(() => { loadRequests() }, [loadRequests])
  useEffect(() => { loadStats() }, [loadStats])

  // Details / View — same dialog, always works regardless of status (requirements 5 & 6).
  const openDetail = async (id) => {
    setDetailLoading(true)
    setRemarks('')
    try {
      const { data } = await getEmployeeRequest(id)
      setDetail(data)
    } catch (err) {
      notify(err.response?.data?.message || 'Could not open the request')
    } finally {
      setDetailLoading(false)
    }
  }

  const refreshAll = async () => {
    await Promise.all([loadRequests(), loadStats()])
  }

  const handleDecision = async (decision) => {
    if (!detail) return
    setProcessing(true)
    try {
      const fn = decision === 'APPROVE' ? approveEmployeeRequest : rejectEmployeeRequest
      const { data } = await fn(detail.requestId, remarks)
      setDetail(data)            // dialog now shows the reviewed state; buttons disappear
      notify(decision === 'APPROVE' ? 'Request approved' : 'Request rejected', 'success')
      await refreshAll()
    } catch (err) {
      notify(err.response?.data?.message || 'Could not process the request')
    } finally {
      setProcessing(false)
    }
  }

  const StatCard = ({ label, value, color }) => (
    <Grid item xs={6} sm={3}>
      <Paper sx={{ p: 2 }} elevation={0} variant="outlined">
        <Typography fontSize={12} color="text.secondary">{label}</Typography>
        <Typography variant="h5" fontWeight={700} sx={{ color: color || 'inherit' }}>
          {loading && requests.length === 0 ? <CircularProgress size={20} /> : value}
        </Typography>
      </Paper>
    </Grid>
  )

  const isPending = detail?.status === 'IN_REVIEW'

  return (
    <Box>
      <Typography variant="h5" fontWeight={700} sx={{ mb: 2 }}>Employee Requests</Typography>

      <Grid container spacing={2} sx={{ mb: 2 }}>
        <StatCard label="Total requests" value={stats.total} />
        <StatCard label="In review" value={stats.inReview} color="#a05a00" />
        <StatCard label="Approved" value={stats.approved} color="#2f4a3c" />
        <StatCard label="Rejected" value={stats.rejected} color="#c0392b" />
      </Grid>

      <Box sx={{ bgcolor: '#fff', borderRadius: 2, p: 2.5 }}>
        <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 2 }}>
          <Typography fontWeight={700}>Incoming Requests</Typography>
          <ToggleButtonGroup size="small" value={filter} exclusive onChange={(e, v) => v && setFilter(v)}>
            {FILTERS.map((f) => (
              <ToggleButton key={f.value} value={f.value}>{f.label}</ToggleButton>
            ))}
          </ToggleButtonGroup>
        </Box>

        <Table>
          <TableHead>
            <TableRow>
              <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>EMPLOYEE / SUBJECT</TableCell>
              <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>TYPE</TableCell>
              <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>PRIORITY</TableCell>
              <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>STATUS</TableCell>
              <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>ACTIONS</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {loading && (
              <TableRow><TableCell colSpan={5} align="center" sx={{ py: 4 }}><CircularProgress size={24} /></TableCell></TableRow>
            )}
            {!loading && requests.length === 0 && (
              <TableRow>
                <TableCell colSpan={5} align="center" sx={{ py: 5, color: '#999' }}>
                  No Employee Requests Found
                </TableCell>
              </TableRow>
            )}
            {!loading && requests.map((r) => (
              <TableRow key={r.requestId} hover>
                <TableCell>
                  <Typography fontWeight={600} fontSize={14}>{r.subject}</Typography>
                  <Typography fontSize={12} color="text.secondary">
                    {r.employeeName}{r.department ? ` · ${r.department}` : ''}
                  </Typography>
                </TableCell>
                <TableCell>{r.requestType}</TableCell>
                <TableCell><Typography fontWeight={600} sx={priorityColor(r.priority)}>{prettyPriority(r.priority)}</Typography></TableCell>
                <TableCell><Chip size="small" label={statusLabel(r.status)} sx={{ fontWeight: 600, ...statusChip(r.status) }} /></TableCell>
                <TableCell>
                  {/* Details/View always works; approve/reject happen inside the dialog. */}
                  <Button size="small" variant="outlined" onClick={() => openDetail(r.requestId)}>
                    {r.status === 'IN_REVIEW' ? 'Detail' : 'View'}
                  </Button>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </Box>

      {/* Details / View dialog */}
      <Dialog open={Boolean(detail) || detailLoading} onClose={() => setDetail(null)} maxWidth="sm" fullWidth>
        <DialogTitle>Request Details</DialogTitle>
        <DialogContent dividers>
          {detailLoading || !detail ? (
            <Box sx={{ display: 'flex', justifyContent: 'center', py: 4 }}><CircularProgress size={24} /></Box>
          ) : (
            <>
              <Grid container spacing={1.5}>
                <Field label="Employee Name" value={detail.employeeName} />
                <Field label="Employee ID" value={detail.employeeId} />
                <Field label="Department" value={detail.department || '—'} />
                <Field label="Request Type" value={detail.requestType} />
                <Field label="Priority" value={prettyPriority(detail.priority)} />
                <Field label="Status" value={statusLabel(detail.status)} />
                <Field label="Submitted" value={dateTime(detail.submittedAt)} full />
                <Field label="Subject" value={detail.subject} full />
                <Field label="Description" value={detail.details || '—'} full />
                <Field label="Attachments" value={detail.hasAttachment ? 'Attached' : 'None'} full />
              </Grid>

              {detail.status !== 'IN_REVIEW' && (
                <>
                  <Divider sx={{ my: 2 }} />
                  <Typography fontWeight={700} fontSize={13} sx={{ mb: 1 }}>Review</Typography>
                  <Grid container spacing={1.5}>
                    <Field label="Reviewed By" value={detail.reviewedByName || '—'} />
                    <Field label="Reviewed At" value={dateTime(detail.reviewedAt)} />
                    <Field label="Remarks" value={detail.remarks || '—'} full />
                  </Grid>
                </>
              )}

              {isPending && (
                <>
                  <Divider sx={{ my: 2 }} />
                  <TextField
                    label="Remarks (optional)" fullWidth multiline rows={2}
                    value={remarks} onChange={(e) => setRemarks(e.target.value)}
                  />
                </>
              )}
            </>
          )}
        </DialogContent>
        <DialogActions sx={{ p: 2 }}>
          <Button onClick={() => setDetail(null)}>Close</Button>
          {isPending && (
            <>
              <Button
                variant="contained" color="error" disabled={processing}
                onClick={() => handleDecision('REJECT')}
              >
                ✕ Reject
              </Button>
              <Button
                variant="contained" sx={{ bgcolor: '#2f4a3c' }} disabled={processing}
                onClick={() => handleDecision('APPROVE')}
              >
                ✓ Approve
              </Button>
            </>
          )}
        </DialogActions>
      </Dialog>

      <Snackbar
        open={snackbar.open}
        autoHideDuration={3500}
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

function Field({ label, value, full }) {
  return (
    <Grid item xs={full ? 12 : 6}>
      <Typography fontSize={11} color="text.secondary" sx={{ textTransform: 'uppercase' }}>{label}</Typography>
      <Typography fontSize={14} sx={{ whiteSpace: 'pre-wrap' }}>{value}</Typography>
    </Grid>
  )
}
