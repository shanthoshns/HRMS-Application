import { useEffect, useState } from 'react'
import { Box, Typography, Paper, CircularProgress, Alert, Divider, Link, TextField, Button } from '@mui/material'
import { getMyNotifications, getMyTeamMessages, markNotificationRead, markAllNotificationsRead, postMyTeamMessage } from '../../api/employeeSelfApi'

function when(iso) {
  if (!iso) return ''
  const d = new Date(iso)
  return Number.isNaN(d.getTime()) ? ''
    : d.toLocaleString('en-GB', { day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit' })
}

export default function EmployeeNotificationsPage() {
  const [items, setItems] = useState([])
  const [messages, setMessages] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  // Click a notification to mark it read (dot fades, bell count drops). Optimistic update.
  const readOne = async (n) => {
    if (n.read) return
    setItems((prev) => prev.map((x) => x.notificationId === n.notificationId ? { ...x, read: true } : x))
    try { await markNotificationRead(n.notificationId) } catch { /* leave optimistic state */ }
  }
  const readAll = async () => {
    setItems((prev) => prev.map((x) => ({ ...x, read: true })))
    try { await markAllNotificationsRead() } catch { /* ignore */ }
  }

  const [reply, setReply] = useState('')
  const [sending, setSending] = useState(false)
  const sendReply = async () => {
    const text = reply.trim()
    if (!text) return
    setSending(true)
    try {
      await postMyTeamMessage(text)
      setReply('')
      const { data } = await getMyTeamMessages()
      setMessages(data)
    } catch { /* ignore */ } finally { setSending(false) }
  }

  useEffect(() => {
    let cancelled = false
    Promise.all([
      getMyNotifications().then(({ data }) => { if (!cancelled) setItems(data) }),
      getMyTeamMessages().then(({ data }) => { if (!cancelled) setMessages(data) }).catch(() => {})
    ])
      .catch((err) => { if (!cancelled) setError(err.response?.data?.message || 'Could not load notifications') })
      .finally(() => { if (!cancelled) setLoading(false) })
    return () => { cancelled = true }
  }, [])

  return (
    <Box>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' }}>
        <Box>
          <Typography variant="h5" fontWeight={700}>Notifications</Typography>
          <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
            Updates for you
          </Typography>
        </Box>
        {items.some((n) => !n.read) && (
          <Link component="button" type="button" onClick={readAll} sx={{ fontSize: 13 }}>
            Mark all as read
          </Link>
        )}
      </Box>

      {!loading && (
        <Paper variant="outlined" elevation={0} sx={{ borderRadius: 2, p: 2.5, mb: 2 }}>
          <Typography fontWeight={700} sx={{ mb: 1.5 }}>Team Messages</Typography>
          {messages.length === 0 ? (
            <Typography variant="body2" color="text.secondary" sx={{ mb: 1.5 }}>
              No messages yet. Say hi to your team! 👋
            </Typography>
          ) : (
            messages.map((m, i) => (
              <Box key={m.messageId ?? i}>
                {i > 0 && <Divider />}
                <Box sx={{ py: 1.2 }}>
                  <Typography variant="body2">{m.body}</Typography>
                  <Typography variant="caption" color="text.secondary">
                    {m.senderName || 'Team'} · {when(m.createdAt)}
                  </Typography>
                </Box>
              </Box>
            ))
          )}
          {/* Two-way: the employee can reply to their team here. */}
          <Box sx={{ display: 'flex', gap: 1, mt: 1.5 }}>
            <TextField fullWidth size="small" placeholder="Message your team…"
                       value={reply} onChange={(e) => setReply(e.target.value)}
                       onKeyDown={(e) => { if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); sendReply() } }} />
            <Button variant="contained" disabled={sending || !reply.trim()}
                    sx={{ bgcolor: '#2f4a3c', '&:hover': { bgcolor: '#25392e' } }}
                    onClick={sendReply}>
              Send
            </Button>
          </Box>
        </Paper>
      )}

      {loading ? (
        <Box sx={{ display: 'flex', justifyContent: 'center', py: 6 }}><CircularProgress /></Box>
      ) : error ? (
        <Alert severity="error">{error}</Alert>
      ) : items.length === 0 ? (
        <Paper variant="outlined" elevation={0} sx={{ borderRadius: 2, p: 5, textAlign: 'center' }}>
          <Typography color="text.secondary">You have no notifications.</Typography>
        </Paper>
      ) : (
        <Paper variant="outlined" elevation={0} sx={{ borderRadius: 2, overflow: 'hidden' }}>
          {items.map((n, i) => (
            <Box key={n.notificationId ?? i}>
              {i > 0 && <Divider />}
              <Box onClick={() => readOne(n)}
                   sx={{ p: 2, display: 'flex', gap: 1.5, alignItems: 'flex-start',
                         cursor: n.read ? 'default' : 'pointer',
                         '&:hover': { bgcolor: n.read ? 'transparent' : '#f7f9f7' } }}>
                <Box sx={{ width: 8, height: 8, borderRadius: '50%', mt: 0.8,
                           bgcolor: n.read ? '#c8d3cc' : '#2f4a3c', flexShrink: 0 }} />
                <Box>
                  <Typography variant="body2" fontWeight={n.read ? 400 : 600}>
                    {n.title}
                  </Typography>
                  {n.message && (
                    <Typography variant="body2" color="text.secondary">{n.message}</Typography>
                  )}
                  <Typography variant="caption" color="text.secondary">{when(n.createdAt)}</Typography>
                </Box>
              </Box>
            </Box>
          ))}
        </Paper>
      )}
    </Box>
  )
}
