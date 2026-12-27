import { useEffect, useState } from 'react'
import {
  Box, Typography, Paper, Button, CircularProgress, Alert, Snackbar, Chip,
  Dialog, DialogTitle, DialogContent, DialogActions, TextField, MenuItem, Divider
} from '@mui/material'
import AddIcon from '@mui/icons-material/AddOutlined'
import { getMyLeaves, applyForLeave } from '../../api/employeeSelfApi'

function fmtDate(iso) {
  if (!iso) return '—'
  const d = new Date(iso)
  return Number.isNaN(d.getTime()) ? '—'
    : d.toLocaleDateString('en-GB', { day: '2-digit', month: '2-digit', year: 'numeric' })
}
const todayIso = () => new Date().toLocaleDateString('en-CA')

const STATUS = {
  PENDING: { label: 'Pending', bg: '#fff4e5', fg: '#a15c00' },
  APPROVED: { label: 'Approved', bg: '#e6f4ea', fg: '#256a3d' },
  REJECTED: { label: 'Rejected', bg: '#fdecea', fg: '#b3261e' },
  APPROVED_BY_TL: { label: 'With HR', bg: '#e8eef7', fg: '#1565c0' }
}

const LEAVE_TYPES = ['Casual', 'Sick', 'Medical', 'Earned', 'Unpaid']

export default function EmployeeLeavesPage() {
  const [leaves, setLeaves] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [open, setOpen] = useState(false)
  const [form, setForm] = useState({ leaveType: 'Casual', fromDate: todayIso(), toDate: todayIso(), reason: '' })
  const [submitting, setSubmitting] = useState(false)
  const [snack, setSnack] = useState({ open: false, message: '', severity: 'success' })

  const load = () => {
    setLoading(true)
    getMyLeaves()
      .then(({ data }) => setLeaves(data))
      .catch((err) => setError(err.response?.data?.message || 'Could not load your leaves'))
      .finally(() => setLoading(false))
  }
  useEffect(() => { load() }, [])

  const submit = async () => {
    if (new Date(form.toDate) < new Date(form.fromDate)) {
      setSnack({ open: true, message: 'End date cannot be before start date', severity: 'error' })
      return
    }
    setSubmitting(true)
    try {
      await applyForLeave(form)
      setOpen(false)
      setForm({ leaveType: 'Casual', fromDate: todayIso(), toDate: todayIso(), reason: '' })
      setSnack({ open: true, message: 'Leave request submitted', severity: 'success' })
      load()
    } catch (err) {
      setSnack({ open: true, message: err.response?.data?.message || 'Could not submit leave', severity: 'error' })
    } finally {
      setSubmitting(false)
    }
  }

  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value })

  return (
    <Box>
      <Box sx={{ display: 'flex', alignItems: 'flex-start', justifyContent: 'space-between' }}>
        <Box>
          <Typography variant="h5" fontWeight={700}>My Leaves</Typography>
          <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
            Apply and track your leave requests
          </Typography>
        </Box>
        <Button variant="contained" startIcon={<AddIcon />} onClick={() => setOpen(true)}
                sx={{ bgcolor: '#2f4a3c', '&:hover': { bgcolor: '#25392e' } }}>
          Apply Leave
        </Button>
      </Box>

      {loading ? (
        <Box sx={{ display: 'flex', justifyContent: 'center', py: 6 }}><CircularProgress /></Box>
      ) : error ? (
        <Alert severity="error">{error}</Alert>
      ) : leaves.length === 0 ? (
        <Paper variant="outlined" elevation={0} sx={{ borderRadius: 2, p: 5, textAlign: 'center' }}>
          <Typography color="text.secondary">You haven't applied for any leave yet.</Typography>
        </Paper>
      ) : (
        <Box sx={{ display: 'flex', flexDirection: 'column', gap: 1.5 }}>
          {leaves.map((lv) => {
            const st = STATUS[lv.status] || { label: lv.status, bg: '#eee', fg: '#555' }
            return (
              <Paper key={lv.leaveId} variant="outlined" elevation={0}
                     sx={{ borderRadius: 2, p: 2, display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
                <Box>
                  <Typography fontWeight={600}>
                    {lv.leaveType} Leave{lv.reason ? ` — ${lv.reason}` : ''}
                  </Typography>
                  <Typography variant="body2" color="text.secondary">
                    {fmtDate(lv.fromDate)} → {fmtDate(lv.toDate)}
                    {lv.days ? ` · ${lv.days} day${lv.days === 1 ? '' : 's'}` : ''}
                  </Typography>
                </Box>
                <Chip size="small" label={st.label} sx={{ bgcolor: st.bg, color: st.fg, fontWeight: 600 }} />
              </Paper>
            )
          })}
        </Box>
      )}

      {/* Apply Leave modal */}
      <Dialog open={open} onClose={() => setOpen(false)} maxWidth="sm" fullWidth>
        <DialogTitle fontWeight={700}>Apply for Leave</DialogTitle>
        <Divider />
        <DialogContent>
          <Typography variant="caption" color="text.secondary">LEAVE TYPE</Typography>
          <TextField select fullWidth size="small" value={form.leaveType} onChange={set('leaveType')} sx={{ mt: 0.5, mb: 2 }}>
            {LEAVE_TYPES.map((t) => <MenuItem key={t} value={t}>{t} Leave</MenuItem>)}
          </TextField>

          <Box sx={{ display: 'flex', gap: 2, mb: 2 }}>
            <Box sx={{ flex: 1 }}>
              <Typography variant="caption" color="text.secondary">FROM DATE</Typography>
              <TextField type="date" fullWidth size="small" value={form.fromDate} onChange={set('fromDate')} sx={{ mt: 0.5 }} />
            </Box>
            <Box sx={{ flex: 1 }}>
              <Typography variant="caption" color="text.secondary">TO DATE</Typography>
              <TextField type="date" fullWidth size="small" value={form.toDate} onChange={set('toDate')} sx={{ mt: 0.5 }} />
            </Box>
          </Box>

          <Typography variant="caption" color="text.secondary">REASON</Typography>
          <TextField fullWidth multiline minRows={3} size="small" placeholder="Brief reason for leave…"
                     value={form.reason} onChange={set('reason')} sx={{ mt: 0.5 }} />
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setOpen(false)} disabled={submitting}>Cancel</Button>
          <Button variant="contained" onClick={submit} disabled={submitting}
                  sx={{ bgcolor: '#2f4a3c', '&:hover': { bgcolor: '#25392e' } }}>
            Submit Request
          </Button>
        </DialogActions>
      </Dialog>

      <Snackbar open={snack.open} autoHideDuration={3000} onClose={() => setSnack({ ...snack, open: false })}>
        <Alert severity={snack.severity} onClose={() => setSnack({ ...snack, open: false })}>
          {snack.message}
        </Alert>
      </Snackbar>
    </Box>
  )
}
