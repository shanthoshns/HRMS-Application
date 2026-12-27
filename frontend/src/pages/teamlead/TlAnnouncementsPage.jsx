import { useCallback, useEffect, useState } from 'react'
import {
  Box, Typography, Paper, Button, CircularProgress, Dialog, DialogTitle, DialogContent,
  DialogActions, TextField, Snackbar, Alert, IconButton, Divider, Grid
} from '@mui/material'
import CampaignIcon from '@mui/icons-material/CampaignOutlined'
import DeleteIcon from '@mui/icons-material/DeleteOutline'
import { getAnnouncements, postAnnouncement, deleteAnnouncement } from '../../api/teamLeadApi'
import TeamMessagePanel from './TeamMessagePanel'

function when(iso) {
  if (!iso) return ''
  const d = new Date(iso)
  return Number.isNaN(d.getTime()) ? ''
    : d.toLocaleString('en-GB', { day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit' })
}

export default function TlAnnouncementsPage() {
  const [items, setItems] = useState([])
  const [loading, setLoading] = useState(true)
  const [open, setOpen] = useState(false)
  const [form, setForm] = useState({ title: '', message: '' })
  const [saving, setSaving] = useState(false)
  const [snackbar, setSnackbar] = useState({ open: false, message: '', severity: 'success' })
  const notify = (message, severity = 'error') => setSnackbar({ open: true, message, severity })

  const load = useCallback(async () => {
    setLoading(true)
    try {
      const { data } = await getAnnouncements()
      setItems(data)
    } catch (err) {
      notify(err.response?.data?.message || 'Could not load announcements')
    } finally { setLoading(false) }
  }, [])

  useEffect(() => { load() }, [load])

  const handlePost = async () => {
    if (!form.title.trim()) { notify('Title is required'); return }
    setSaving(true)
    try {
      await postAnnouncement(form)
      notify('Announcement posted', 'success')
      setOpen(false)
      setForm({ title: '', message: '' })
      await load()
    } catch (err) {
      notify(err.response?.data?.message || 'Could not post the announcement')
    } finally { setSaving(false) }
  }

  const remove = async (id) => {
    try { await deleteAnnouncement(id); await load() }
    catch (err) { notify(err.response?.data?.message || 'Could not remove it') }
  }

  return (
    <Box>
      <Typography variant="h5" fontWeight={700}>Communication</Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
        Send announcements &amp; messages to your team
      </Typography>

      <Grid container spacing={2}>
      <Grid item xs={12} md={6}>
      <Paper variant="outlined" elevation={0} sx={{ borderRadius: 2, p: 2.5 }}>
        <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 2 }}>
          <Typography fontWeight={700}>Team Announcements</Typography>
          <Button variant="contained" sx={{ bgcolor: '#2f4a3c' }} onClick={() => setOpen(true)}>
            + Post
          </Button>
        </Box>

        {loading && <Box sx={{ display: 'flex', justifyContent: 'center', py: 4 }}><CircularProgress size={24} /></Box>}

        {!loading && items.length === 0 && (
          <Typography color="text.secondary" sx={{ py: 4, textAlign: 'center' }}>
            No announcements yet.
          </Typography>
        )}

        {!loading && items.map((a, i) => (
          <Box key={a.announcementId}>
            {i > 0 && <Divider />}
            <Box sx={{ display: 'flex', alignItems: 'flex-start', gap: 1.5, py: 1.5 }}>
              <CampaignIcon sx={{ color: '#2f4a3c', fontSize: 20, mt: 0.3 }} />
              <Box sx={{ flex: 1 }}>
                <Typography fontSize={14} fontWeight={600}>{a.title}</Typography>
                {a.message && (
                  <Typography fontSize={13} color="text.secondary" sx={{ whiteSpace: 'pre-wrap' }}>
                    {a.message}
                  </Typography>
                )}
                <Typography fontSize={11.5} color="text.secondary" sx={{ mt: 0.5 }}>
                  {a.postedByName || '—'} · {when(a.createdAt)}
                </Typography>
              </Box>
              <IconButton size="small" onClick={() => remove(a.announcementId)}>
                <DeleteIcon fontSize="small" />
              </IconButton>
            </Box>
          </Box>
        ))}
      </Paper>
      </Grid>
      <Grid item xs={12} md={6}>
        <TeamMessagePanel onError={(m) => notify(m)} />
      </Grid>
      </Grid>

      <Dialog open={open} onClose={() => setOpen(false)} maxWidth="xs" fullWidth>
        <DialogTitle>Post Announcement</DialogTitle>
        <DialogContent>
          <TextField label="Title" fullWidth margin="normal" placeholder="e.g. Team meeting Friday 3pm"
                     value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} />
          <TextField label="Message" fullWidth margin="normal" multiline rows={4}
                     placeholder="Announcement details…"
                     value={form.message} onChange={(e) => setForm({ ...form, message: e.target.value })} />
        </DialogContent>
        <DialogActions sx={{ p: 2 }}>
          <Button onClick={() => setOpen(false)}>Cancel</Button>
          <Button variant="contained" sx={{ bgcolor: '#2f4a3c' }} onClick={handlePost} disabled={saving}>
            {saving ? 'Posting…' : 'Post'}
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
