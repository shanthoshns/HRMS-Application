import { useEffect, useState } from 'react'
import { Box, Typography, Button, CircularProgress, Alert } from '@mui/material'
import { getNotifications, markNotificationRead, markAllNotificationsRead } from '../api/notificationApi'

function timeAgo(iso) {
  if (!iso) return ''
  const d = new Date(iso)
  if (Number.isNaN(d.getTime())) return ''
  return d.toLocaleString('en-GB', {
    day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit'
  })
}

export default function NotificationsPage() {
  const [notifications, setNotifications] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const load = () => {
    setLoading(true)
    getNotifications()
      .then(({ data }) => setNotifications(data))
      .catch(() => setError('Could not load notifications'))
      .finally(() => setLoading(false))
  }

  useEffect(() => { load() }, [])

  const handleMarkRead = async (id) => {
    try {
      await markNotificationRead(id)
      setNotifications((list) =>
        list.map((n) => (n.notificationId === id ? { ...n, read: true } : n)))
    } catch { /* non-critical */ }
  }

  const handleMarkAll = async () => {
    try {
      await markAllNotificationsRead()
      setNotifications((list) => list.map((n) => ({ ...n, read: true })))
    } catch { /* non-critical */ }
  }

  const hasUnread = notifications.some((n) => !n.read)

  return (
    <Box>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 2 }}>
        <Typography variant="h5" fontWeight={700}>Notifications</Typography>
        {hasUnread && (
          <Button size="small" onClick={handleMarkAll}>Mark all as read</Button>
        )}
      </Box>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

      <Box sx={{ bgcolor: '#fff', borderRadius: 2, p: 2.5 }}>
        {loading && (
          <Box sx={{ display: 'flex', justifyContent: 'center', py: 4 }}><CircularProgress size={24} /></Box>
        )}
        {!loading && notifications.length === 0 && (
          <Typography color="text.secondary" sx={{ py: 4, textAlign: 'center' }}>
            No notifications yet.
          </Typography>
        )}
        {!loading && notifications.map((n, i) => (
          <Box
            key={n.notificationId}
            onClick={() => !n.read && handleMarkRead(n.notificationId)}
            sx={{
              display: 'flex', alignItems: 'flex-start', gap: 1.5, py: 1.5,
              borderBottom: i < notifications.length - 1 ? '1px solid #f0f0f0' : 'none',
              cursor: n.read ? 'default' : 'pointer',
              opacity: n.read ? 0.6 : 1
            }}
          >
            <Box sx={{ width: 8, height: 8, borderRadius: '50%', bgcolor: n.read ? '#ccc' : '#2f4a3c', mt: 0.7 }} />
            <Box sx={{ flex: 1 }}>
              <Typography fontSize={14} fontWeight={n.read ? 400 : 600}>{n.title}</Typography>
              {n.message && (
                <Typography
                  fontSize={13}
                  color="text.secondary"
                  sx={{ whiteSpace: 'pre-wrap', wordBreak: 'break-word' }}
                >
                  {n.message}
                </Typography>
              )}
              <Typography fontSize={12} color="text.secondary">{timeAgo(n.createdAt)}</Typography>
            </Box>
          </Box>
        ))}
      </Box>
    </Box>
  )
}
