import { useCallback, useEffect, useState } from 'react'
import {
  Box, Typography, Paper, Button, Avatar, Chip, Rating, CircularProgress,
  Dialog, DialogTitle, DialogContent, DialogActions, TextField, MenuItem,
  Snackbar, Alert, Divider
} from '@mui/material'
import { getReviews, createReview, updateReview, deleteReview, getMyTeam } from '../../api/teamLeadApi'

const initials = (n) => (n ? n.trim().split(/\s+/).slice(0, 2).map((p) => p[0]).join('').toUpperCase() : '?')
const AVATAR_COLORS = ['#5b8def', '#8e5bef', '#e05b5b', '#2f8f5b', '#e0955b', '#2fa8a8']
const colorFor = (id) => AVATAR_COLORS[(Number(id) || 0) % AVATAR_COLORS.length]

/** Defaults to the current quarter, e.g. "Q3 2026". */
const currentCycle = () => {
  const d = new Date()
  return `Q${Math.floor(d.getMonth() / 3) + 1} ${d.getFullYear()}`
}

const emptyForm = { employeeId: '', rating: 3, reviewCycle: currentCycle(), comments: '', flagged: false }

export default function TlPerformanceReviewsPage() {
  const [reviews, setReviews] = useState([])
  const [team, setTeam] = useState([])
  const [loading, setLoading] = useState(true)
  const [open, setOpen] = useState(false)
  const [editing, setEditing] = useState(null)
  const [form, setForm] = useState(emptyForm)
  const [saving, setSaving] = useState(false)
  const [snackbar, setSnackbar] = useState({ open: false, message: '', severity: 'success' })
  const notify = (message, severity = 'error') => setSnackbar({ open: true, message, severity })

  const load = useCallback(async () => {
    setLoading(true)
    try {
      const { data } = await getReviews()
      setReviews(data)
    } catch (err) {
      notify(err.response?.data?.message || 'Could not load reviews')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    load()
    getMyTeam().then(({ data }) => setTeam(data)).catch(() => setTeam([]))
  }, [load])

  const openAdd = () => { setEditing(null); setForm(emptyForm); setOpen(true) }

  const openEdit = (r) => {
    setEditing(r)
    setForm({
      employeeId: r.employeeId ?? '',
      rating: r.rating ?? 3,
      reviewCycle: r.reviewCycle || currentCycle(),
      comments: r.comments || '',
      flagged: Boolean(r.flagged)
    })
    setOpen(true)
  }

  const handleSubmit = async () => {
    if (!form.employeeId) { notify('Choose an employee'); return }
    setSaving(true)
    try {
      const payload = { ...form, employeeId: Number(form.employeeId), rating: Number(form.rating) }
      if (editing) {
        await updateReview(editing.reviewId, payload)
        notify('Review updated', 'success')
      } else {
        await createReview(payload)
        notify('Review submitted', 'success')
      }
      setOpen(false)
      await load()
    } catch (err) {
      notify(err.response?.data?.message || 'Could not save the review')
    } finally { setSaving(false) }
  }

  const remove = async (id) => {
    try { await deleteReview(id); notify('Review removed', 'success'); await load() }
    catch (err) { notify(err.response?.data?.message || 'Could not remove the review') }
  }

  return (
    <Box>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', flexWrap: 'wrap' }}>
        <Box>
          <Typography variant="h5" fontWeight={700}>Performance Reviews</Typography>
          <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
            {currentCycle()} review cycle
          </Typography>
        </Box>
        <Button variant="contained" sx={{ bgcolor: '#2f4a3c' }} onClick={openAdd}
                disabled={team.length === 0}>
          + Add Review
        </Button>
      </Box>

      <Paper variant="outlined" elevation={0} sx={{ borderRadius: 2, p: 1 }}>
        {loading && <Box sx={{ display: 'flex', justifyContent: 'center', py: 5 }}><CircularProgress size={26} /></Box>}

        {!loading && reviews.length === 0 && (
          <Typography color="text.secondary" sx={{ py: 5, textAlign: 'center' }}>
            {team.length === 0
              ? 'No team members yet — ask HR to assign people to you first.'
              : 'No reviews yet. Use “Add Review” to write the first one.'}
          </Typography>
        )}

        {!loading && reviews.map((r, i) => (
          <Box key={r.reviewId}>
            {i > 0 && <Divider />}
            <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.5, p: 2, flexWrap: 'wrap' }}>
              <Avatar sx={{ width: 38, height: 38, fontSize: 13, bgcolor: colorFor(r.employeeId) }}>
                {initials(r.employeeName)}
              </Avatar>
              <Box sx={{ flex: 1, minWidth: 180 }}>
                <Typography fontSize={14} fontWeight={600}>{r.employeeName}</Typography>
                <Typography fontSize={12} color="text.secondary">
                  {r.roleTitle || '—'}{r.reviewCycle ? ` · ${r.reviewCycle}` : ''}
                </Typography>
                {r.comments && (
                  <Typography fontSize={12.5} color="text.secondary" sx={{ mt: 0.5 }}>
                    {r.comments}
                  </Typography>
                )}
              </Box>
              <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
                <Rating value={r.rating} max={5} readOnly size="small" />
                {r.flagged && (
                  <Chip size="small" label="Flagged"
                        sx={{ height: 22, fontSize: 11, fontWeight: 600, bgcolor: '#fdecea', color: '#c0392b' }} />
                )}
                <Button size="small" onClick={() => openEdit(r)}>Edit</Button>
                <Button size="small" color="error" onClick={() => remove(r.reviewId)}>Delete</Button>
              </Box>
            </Box>
          </Box>
        ))}
      </Paper>

      <Dialog open={open} onClose={() => setOpen(false)} maxWidth="xs" fullWidth>
        <DialogTitle>{editing ? 'Edit Performance Review' : 'Add Performance Review'}</DialogTitle>
        <DialogContent>
          <TextField select label="Employee" fullWidth margin="normal" value={form.employeeId}
                     disabled={Boolean(editing)}
                     onChange={(e) => setForm({ ...form, employeeId: e.target.value })}>
            {team.map((m) => (
              <MenuItem key={m.employeeId} value={m.employeeId}>{m.fullName}</MenuItem>
            ))}
          </TextField>

          <Typography fontSize={12} color="text.secondary" sx={{ mt: 1.5 }}>Rating (1–5)</Typography>
          <Rating value={Number(form.rating)} max={5}
                  onChange={(e, v) => setForm({ ...form, rating: v || 1 })} />

          <TextField label="Review Cycle" fullWidth margin="normal" placeholder="e.g. Q3 2026"
                     value={form.reviewCycle} onChange={(e) => setForm({ ...form, reviewCycle: e.target.value })} />
          <TextField label="Comments" fullWidth margin="normal" multiline rows={3}
                     placeholder="Add your review…"
                     value={form.comments} onChange={(e) => setForm({ ...form, comments: e.target.value })} />
          <TextField select label="Flag for attention" fullWidth margin="normal"
                     value={form.flagged ? 'yes' : 'no'}
                     onChange={(e) => setForm({ ...form, flagged: e.target.value === 'yes' })}>
            <MenuItem value="no">No</MenuItem>
            <MenuItem value="yes">Yes — needs attention</MenuItem>
          </TextField>
        </DialogContent>
        <DialogActions sx={{ p: 2 }}>
          <Button onClick={() => setOpen(false)}>Cancel</Button>
          <Button variant="contained" sx={{ bgcolor: '#2f4a3c' }} onClick={handleSubmit} disabled={saving}>
            {saving ? 'Saving…' : 'Submit Review'}
          </Button>
        </DialogActions>
      </Dialog>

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
