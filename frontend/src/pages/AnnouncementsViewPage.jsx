import { useEffect, useState } from 'react'
import { Box, Typography, Paper, CircularProgress, Alert, Divider } from '@mui/material'
import CampaignIcon from '@mui/icons-material/CampaignOutlined'
import { getAnnouncements } from '../api/teamLeadApi'

/**
 * HR/Admin read-only view of team announcements.
 *
 * Notifications only carry a 500-character preview, so this is where the full text lives.
 * Posting stays with team leads — HR reads, it doesn't author.
 */
function when(iso) {
  if (!iso) return ''
  const d = new Date(iso)
  return Number.isNaN(d.getTime()) ? ''
    : d.toLocaleString('en-GB', { day: '2-digit', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' })
}

export default function AnnouncementsViewPage() {
  const [items, setItems] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let cancelled = false
    getAnnouncements()
      .then(({ data }) => { if (!cancelled) setItems(data) })
      .catch((err) => {
        if (!cancelled) setError(err.response?.data?.message || 'Could not load announcements')
      })
      .finally(() => { if (!cancelled) setLoading(false) })
    return () => { cancelled = true }
  }, [])

  return (
    <Box>
      <Typography variant="h5" fontWeight={700}>Announcements</Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
        Posted by team leads
      </Typography>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

      <Paper variant="outlined" elevation={0} sx={{ borderRadius: 2, p: 2.5 }}>
        {loading && <Box sx={{ display: 'flex', justifyContent: 'center', py: 4 }}><CircularProgress size={24} /></Box>}

        {!loading && items.length === 0 && !error && (
          <Typography color="text.secondary" sx={{ py: 4, textAlign: 'center' }}>
            No announcements yet.
          </Typography>
        )}

        {!loading && items.map((a, i) => (
          <Box key={a.announcementId}>
            {i > 0 && <Divider />}
            <Box sx={{ display: 'flex', alignItems: 'flex-start', gap: 1.5, py: 2 }}>
              <CampaignIcon sx={{ color: '#2f4a3c', fontSize: 20, mt: 0.3 }} />
              <Box sx={{ flex: 1, minWidth: 0 }}>
                <Typography fontSize={14.5} fontWeight={600}>{a.title}</Typography>
                {a.message && (
                  <Typography
                    fontSize={13.5}
                    color="text.secondary"
                    sx={{ mt: 0.5, whiteSpace: 'pre-wrap', wordBreak: 'break-word' }}
                  >
                    {a.message}
                  </Typography>
                )}
                <Typography fontSize={11.5} color="text.secondary" sx={{ mt: 1 }}>
                  {a.postedByName || '—'} · {when(a.createdAt)}
                </Typography>
              </Box>
            </Box>
          </Box>
        ))}
      </Paper>
    </Box>
  )
}
