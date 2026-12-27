import { useEffect, useRef, useState } from 'react'
import {
  Box, Typography, Paper, Button, CircularProgress, Alert, Snackbar, Chip,
  Dialog, DialogTitle, DialogContent, DialogActions, TextField, MenuItem, Divider, ToggleButton, ToggleButtonGroup
} from '@mui/material'
import AddIcon from '@mui/icons-material/AddOutlined'
import UploadIcon from '@mui/icons-material/UploadFileOutlined'
import { getMyRequests, createMyRequestMultipart, getMyProfile } from '../../api/employeeSelfApi'

function fmtDate(iso) {
  if (!iso) return ''
  const d = new Date(iso)
  return Number.isNaN(d.getTime()) ? '' : d.toLocaleDateString('en-GB', { day: '2-digit', month: 'short', year: 'numeric' })
}

const STATUS = {
  IN_REVIEW: { label: 'Pending', bg: '#fff4e5', fg: '#a15c00' },
  PENDING: { label: 'Pending', bg: '#fff4e5', fg: '#a15c00' },
  APPROVED: { label: 'Approved', bg: '#e6f4ea', fg: '#256a3d' },
  REJECTED: { label: 'Rejected', bg: '#fdecea', fg: '#b3261e' }
}
const REQUEST_TYPES = ['Certificate request', 'Work from home', 'Hardware', 'Reimbursement', 'Other']

export default function EmployeeRequestsPage() {
  const [rows, setRows] = useState([])
  const [profile, setProfile] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [open, setOpen] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [snack, setSnack] = useState({ open: false, message: '', severity: 'success' })
  const [form, setForm] = useState({ requestType: '', dateNeededBy: '', subject: '', details: '', priority: 'LOW' })
  const [file, setFile] = useState(null)
  const fileRef = useRef(null)

  const load = () => {
    setLoading(true)
    Promise.all([
      getMyRequests().then(({ data }) => setRows(data)),
      getMyProfile().then(({ data }) => setProfile(data)).catch(() => {})
    ])
      .catch((err) => setError(err.response?.data?.message || 'Could not load your requests'))
      .finally(() => setLoading(false))
  }
  useEffect(() => { load() }, [])

  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value })

  const submit = async () => {
    if (!form.subject.trim() || !form.requestType) {
      setSnack({ open: true, message: 'Subject and request type are required', severity: 'error' })
      return
    }
    setSubmitting(true)
    try {
      const fd = new FormData()
      fd.append('subject', form.subject)
      fd.append('requestType', form.requestType)
      fd.append('priority', form.priority)
      if (form.details) fd.append('details', form.details)
      if (form.dateNeededBy) fd.append('dateNeededBy', form.dateNeededBy)
      if (file) fd.append('attachment', file)
      await createMyRequestMultipart(fd)
      setOpen(false)
      setForm({ requestType: '', dateNeededBy: '', subject: '', details: '', priority: 'LOW' })
      setFile(null)
      setSnack({ open: true, message: 'Request submitted', severity: 'success' })
      load()
    } catch (err) {
      setSnack({ open: true, message: err.response?.data?.message || 'Could not submit request', severity: 'error' })
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <Box>
      <Box sx={{ display: 'flex', alignItems: 'flex-start', justifyContent: 'space-between' }}>
        <Box>
          <Typography variant="h5" fontWeight={700}>My Requests</Typography>
          <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
            Raise and track requests sent to HR
          </Typography>
        </Box>
        <Button variant="contained" startIcon={<AddIcon />} onClick={() => setOpen(true)}
                sx={{ bgcolor: '#2f4a3c', '&:hover': { bgcolor: '#25392e' } }}>
          New Request
        </Button>
      </Box>

      {loading ? (
        <Box sx={{ display: 'flex', justifyContent: 'center', py: 6 }}><CircularProgress /></Box>
      ) : error ? (
        <Alert severity="error">{error}</Alert>
      ) : rows.length === 0 ? (
        <Paper variant="outlined" elevation={0} sx={{ borderRadius: 2, p: 5, textAlign: 'center' }}>
          <Typography color="text.secondary">You haven't raised any requests yet.</Typography>
        </Paper>
      ) : (
        <Box sx={{ display: 'flex', flexDirection: 'column', gap: 1.5 }}>
          {rows.map((r) => {
            const st = STATUS[r.status] || { label: r.status, bg: '#eee', fg: '#555' }
            return (
              <Paper key={r.requestId} variant="outlined" elevation={0} sx={{ borderRadius: 2, p: 2 }}>
                <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' }}>
                  <Box>
                    <Typography fontWeight={600}>{r.subject}</Typography>
                    <Typography variant="caption" color="text.secondary">
                      {r.requestType}
                      {r.dateNeededBy ? ` · Needed by ${fmtDate(r.dateNeededBy)}` : ''}
                      {r.submittedAt ? ` · Submitted ${fmtDate(r.submittedAt)}` : ''}
                    </Typography>
                    {r.details && (
                      <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>{r.details}</Typography>
                    )}
                  </Box>
                  <Chip size="small" label={st.label} sx={{ bgcolor: st.bg, color: st.fg, fontWeight: 600 }} />
                </Box>
                <Box sx={{ display: 'flex', gap: 1, mt: 1, alignItems: 'center' }}>
                  {r.priority && (
                    <Typography variant="caption" color="text.secondary">● {r.priority} priority</Typography>
                  )}
                  {r.attachmentPath && (
                    <Typography variant="caption" color="text.secondary">📎 attachment</Typography>
                  )}
                </Box>
              </Paper>
            )
          })}
        </Box>
      )}

      {/* New Request modal */}
      <Dialog open={open} onClose={() => setOpen(false)} maxWidth="sm" fullWidth>
        <DialogTitle sx={{ bgcolor: '#2f4a3c', color: '#fff', fontWeight: 700 }}>New Request</DialogTitle>
        <DialogContent sx={{ pt: 2 }}>
          <Box sx={{ display: 'flex', gap: 2, mt: 1, mb: 2 }}>
            <TextField label="Employee name" fullWidth size="small" value={profile?.fullName || ''} disabled />
            <TextField label="Department" fullWidth size="small" value={profile?.departmentName || ''} disabled />
          </Box>
          <Box sx={{ display: 'flex', gap: 2, mb: 2 }}>
            <TextField select label="Request type *" fullWidth size="small" value={form.requestType} onChange={set('requestType')}>
              {REQUEST_TYPES.map((t) => <MenuItem key={t} value={t}>{t}</MenuItem>)}
            </TextField>
            <TextField type="date" label="Date needed by" fullWidth size="small"
                       InputLabelProps={{ shrink: true }} value={form.dateNeededBy} onChange={set('dateNeededBy')} />
          </Box>
          <TextField label="Subject *" fullWidth size="small" sx={{ mb: 2 }}
                     placeholder="Brief title for your request" value={form.subject} onChange={set('subject')} />
          <TextField label="Description *" fullWidth multiline minRows={3} size="small" sx={{ mb: 2 }}
                     placeholder="Describe your request in detail…" value={form.details} onChange={set('details')} />

          <Typography variant="caption" color="text.secondary">Priority</Typography>
          <Box sx={{ mb: 2, mt: 0.5 }}>
            <ToggleButtonGroup exclusive size="small" value={form.priority}
                               onChange={(_, v) => v && setForm({ ...form, priority: v })}>
              <ToggleButton value="LOW">↓ Low</ToggleButton>
              <ToggleButton value="MEDIUM">— Medium</ToggleButton>
              <ToggleButton value="HIGH">↑ High</ToggleButton>
            </ToggleButtonGroup>
          </Box>

          <Typography variant="caption" color="text.secondary">Attachment (optional)</Typography>
          <Paper variant="outlined" onClick={() => fileRef.current?.click()}
                 sx={{ mt: 0.5, p: 2, textAlign: 'center', cursor: 'pointer', borderStyle: 'dashed' }}>
            <UploadIcon fontSize="small" sx={{ mr: 1, verticalAlign: 'middle' }} />
            {file ? file.name : 'Click to upload (PDF, DOC, JPG — max 5 MB)'}
            <input ref={fileRef} type="file" hidden accept=".pdf,.doc,.docx,.jpg,.jpeg,.png"
                   onChange={(e) => setFile(e.target.files?.[0] || null)} />
          </Paper>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setOpen(false)} disabled={submitting}>Cancel</Button>
          <Button variant="contained" onClick={submit} disabled={submitting}
                  sx={{ bgcolor: '#2f4a3c', '&:hover': { bgcolor: '#25392e' } }}>
            Submit request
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
