import { useCallback, useEffect, useState } from 'react'
import {
  Box, Typography, Paper, Table, TableHead, TableRow, TableCell, TableBody, Chip,
  Button, IconButton, Tooltip, CircularProgress, Snackbar, Alert, Dialog, DialogTitle,
  DialogContent, DialogActions, TextField, MenuItem
} from '@mui/material'
import AddIcon from '@mui/icons-material/AddOutlined'
import AttachFileIcon from '@mui/icons-material/AttachFileOutlined'
import UploadFileIcon from '@mui/icons-material/UploadFileOutlined'
import { getMyRequests, createMyRequest, getMyRequestAttachment } from '../../api/employeeSelfApi'

// Free-form on the backend; these are just the common ones offered in the picker.
const REQUEST_TYPES = [
  'Certificate', 'Work From Home', 'Equipment', 'Reimbursement',
  'Document', 'Address Change', 'Other'
]
const PRIORITIES = ['LOW', 'MEDIUM', 'HIGH']
const ACCEPT = '.pdf,.doc,.docx,.jpg,.jpeg,.png'

const STATUS_STYLE = {
  IN_REVIEW: { label: 'In Review', bgcolor: '#fff3e0', color: '#a05a00' },
  APPROVED: { label: 'Approved', bgcolor: '#e6f4ea', color: '#2f4a3c' },
  REJECTED: { label: 'Rejected', bgcolor: '#fdecea', color: '#c0392b' }
}
const statusStyle = (s) => STATUS_STYLE[s] || { label: s || 'Unknown', bgcolor: '#f0f0f0', color: '#666' }

const PRIORITY_STYLE = {
  HIGH: { label: 'High', bgcolor: '#fdecea', color: '#c0392b' },
  MEDIUM: { label: 'Medium', bgcolor: '#fff3e0', color: '#a05a00' },
  LOW: { label: 'Low', bgcolor: '#e6f4ea', color: '#2e7d32' }
}
const priorityStyle = (p) => PRIORITY_STYLE[p] || { label: p || '—', bgcolor: '#f0f0f0', color: '#666' }

const fmt = (iso) => {
  if (!iso) return '—'
  const d = new Date(iso)
  return Number.isNaN(d.getTime()) ? iso : d.toLocaleDateString('en-GB')
}
const today = () => new Date().toISOString().slice(0, 10)

const EMPTY_FORM = {
  subject: '', requestType: 'Certificate', priority: 'MEDIUM', dateNeededBy: '', details: ''
}

export default function EmployeeMyRequestsPage() {
  const [rows, setRows] = useState([])
  const [loading, setLoading] = useState(true)
  const [open, setOpen] = useState(false)
  const [form, setForm] = useState(EMPTY_FORM)
  const [file, setFile] = useState(null)
  const [saving, setSaving] = useState(false)
  const [openingId, setOpeningId] = useState(null)
  const [snack, setSnack] = useState({ open: false, message: '', severity: 'success' })
  const notify = (message, severity = 'error') => setSnack({ open: true, message, severity })

  const load = useCallback(async () => {
    setLoading(true)
    try {
      const { data } = await getMyRequests()
      setRows(Array.isArray(data) ? data : [])
    } catch (err) {
      notify(err.response?.data?.message || 'Could not load your requests')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => { load() }, [load])

  const setField = (k) => (e) => setForm((f) => ({ ...f, [k]: e.target.value }))
  const canSubmit = form.subject.trim() && form.requestType && !saving

  const closeModal = () => {
    if (saving) return
    setOpen(false); setForm(EMPTY_FORM); setFile(null)
  }

  const onPickFile = (e) => {
    const f = e.target.files?.[0]
    if (f && f.size > 10 * 1024 * 1024) {
      notify('Attachment must be 10 MB or smaller'); e.target.value = ''; return
    }
    setFile(f || null)
  }

  const submit = async () => {
    setSaving(true)
    try {
      const fd = new FormData()
      fd.append('subject', form.subject.trim())
      fd.append('requestType', form.requestType)
      fd.append('priority', form.priority)
      if (form.details.trim()) fd.append('details', form.details.trim())
      if (form.dateNeededBy) fd.append('dateNeededBy', form.dateNeededBy)
      if (file) fd.append('attachment', file)
      await createMyRequest(fd)
      notify('Request submitted', 'success')
      setOpen(false); setForm(EMPTY_FORM); setFile(null)
      await load()
    } catch (err) {
      notify(err.response?.data?.message || 'Could not submit your request')
    } finally {
      setSaving(false)
    }
  }

  // Fetch the attachment as a blob and open it in a new tab (the endpoint is authed, so a
  // plain link with the bearer token wouldn't work).
  const openAttachment = async (id) => {
    setOpeningId(id)
    try {
      const { data } = await getMyRequestAttachment(id)
      const url = URL.createObjectURL(data)
      window.open(url, '_blank', 'noopener')
      setTimeout(() => URL.revokeObjectURL(url), 60000)
    } catch (err) {
      notify(err.response?.data?.message || 'Could not open the attachment')
    } finally {
      setOpeningId(null)
    }
  }

  return (
    <Box>
      <Box sx={{ display: 'flex', alignItems: 'flex-start', justifyContent: 'space-between', mb: 2, gap: 2 }}>
        <Box>
          <Typography variant="h5" fontWeight={700}>My Requests</Typography>
          <Typography variant="body2" color="text.secondary">
            Raise a request to HR and track its status
          </Typography>
        </Box>
        <Button variant="contained" startIcon={<AddIcon />}
                onClick={() => setOpen(true)}
                sx={{ bgcolor: '#2f4a3c', '&:hover': { bgcolor: '#25392e' }, flexShrink: 0 }}>
          New Request
        </Button>
      </Box>

      <Paper variant="outlined" elevation={0} sx={{ borderRadius: 2, p: 2.5 }}>
        <Typography fontWeight={700} sx={{ mb: 1.5 }}>My Requests</Typography>
        {loading ? (
          <Box sx={{ display: 'flex', justifyContent: 'center', py: 4 }}><CircularProgress size={22} /></Box>
        ) : rows.length === 0 ? (
          <Typography color="text.secondary" sx={{ py: 3, textAlign: 'center' }}>
            You haven't raised any requests yet.
          </Typography>
        ) : (
          <Table size="small">
            <TableHead>
              <TableRow>
                {['SUBJECT', 'TYPE', 'PRIORITY', 'NEEDED BY', 'STATUS', 'REMARKS', ''].map((h, i) => (
                  <TableCell key={i} sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>{h}</TableCell>
                ))}
              </TableRow>
            </TableHead>
            <TableBody>
              {rows.map((r) => {
                const st = statusStyle(r.status)
                const pr = priorityStyle(r.priority)
                return (
                  <TableRow key={r.requestId} hover>
                    <TableCell>
                      <Typography fontSize={14} fontWeight={600}>{r.subject}</Typography>
                      {r.details && (
                        <Typography fontSize={12} color="text.secondary" noWrap sx={{ maxWidth: 260 }}>
                          {r.details}
                        </Typography>
                      )}
                    </TableCell>
                    <TableCell><Chip size="small" label={r.requestType || '—'} variant="outlined" /></TableCell>
                    <TableCell>
                      <Chip size="small" label={pr.label} sx={{ fontWeight: 600, bgcolor: pr.bgcolor, color: pr.color }} />
                    </TableCell>
                    <TableCell>{fmt(r.dateNeededBy)}</TableCell>
                    <TableCell>
                      <Chip size="small" label={st.label} sx={{ fontWeight: 600, bgcolor: st.bgcolor, color: st.color }} />
                    </TableCell>
                    <TableCell>
                      <Typography fontSize={13} color="text.secondary" sx={{ maxWidth: 200 }}>
                        {r.remarks || '—'}
                      </Typography>
                    </TableCell>
                    <TableCell align="right">
                      {r.hasAttachment && (
                        <Tooltip title="View attachment">
                          <span>
                            <IconButton size="small" disabled={openingId === r.requestId}
                                        onClick={() => openAttachment(r.requestId)}>
                              {openingId === r.requestId
                                ? <CircularProgress size={16} />
                                : <AttachFileIcon fontSize="small" />}
                            </IconButton>
                          </span>
                        </Tooltip>
                      )}
                    </TableCell>
                  </TableRow>
                )
              })}
            </TableBody>
          </Table>
        )}
      </Paper>

      {/* New Request modal */}
      <Dialog open={open} onClose={closeModal} fullWidth maxWidth="sm">
        <DialogTitle sx={{ fontWeight: 700 }}>New Request</DialogTitle>
        <DialogContent dividers>
          <Box sx={{ display: 'flex', flexDirection: 'column', gap: 2, mt: 0.5 }}>
            <TextField label="Subject" value={form.subject} onChange={setField('subject')}
                       fullWidth required placeholder="e.g. Experience certificate" />
            <Box sx={{ display: 'flex', gap: 2 }}>
              <TextField select label="Type" value={form.requestType}
                         onChange={setField('requestType')} fullWidth>
                {REQUEST_TYPES.map((t) => <MenuItem key={t} value={t}>{t}</MenuItem>)}
              </TextField>
              <TextField select label="Priority" value={form.priority}
                         onChange={setField('priority')} fullWidth>
                {PRIORITIES.map((p) => (
                  <MenuItem key={p} value={p}>{p.charAt(0) + p.slice(1).toLowerCase()}</MenuItem>
                ))}
              </TextField>
            </Box>
            <TextField label="Needed by" type="date" value={form.dateNeededBy}
                       onChange={setField('dateNeededBy')} fullWidth
                       InputLabelProps={{ shrink: true }} inputProps={{ min: today() }}
                       helperText="Optional — when you need this actioned by" />
            <TextField label="Details" value={form.details} onChange={setField('details')}
                       fullWidth multiline minRows={3}
                       placeholder="Describe what you need" />

            {/* Attachment */}
            <Box>
              <Button component="label" variant="outlined" startIcon={<UploadFileIcon />}
                      sx={{ color: '#2f4a3c', borderColor: '#2f4a3c' }}>
                {file ? 'Change file' : 'Attach a file'}
                <input hidden type="file" accept={ACCEPT} onChange={onPickFile} />
              </Button>
              {file && (
                <Typography variant="caption" color="text.secondary" sx={{ ml: 1.5 }}>
                  {file.name}
                </Typography>
              )}
              <Typography variant="caption" color="text.secondary" sx={{ display: 'block', mt: 0.5 }}>
                Optional · PDF, Word or image · up to 10 MB
              </Typography>
            </Box>
          </Box>
        </DialogContent>
        <DialogActions sx={{ px: 3, py: 2 }}>
          <Button onClick={closeModal} disabled={saving}>Cancel</Button>
          <Button variant="contained" onClick={submit} disabled={!canSubmit}
                  sx={{ bgcolor: '#2f4a3c', '&:hover': { bgcolor: '#25392e' } }}>
            {saving ? 'Submitting…' : 'Submit'}
          </Button>
        </DialogActions>
      </Dialog>

      <Snackbar open={snack.open} autoHideDuration={3500}
                onClose={() => setSnack({ ...snack, open: false })}
                anchorOrigin={{ vertical: 'top', horizontal: 'right' }}>
        <Alert severity={snack.severity} onClose={() => setSnack({ ...snack, open: false })}>
          {snack.message}
        </Alert>
      </Snackbar>
    </Box>
  )
}
