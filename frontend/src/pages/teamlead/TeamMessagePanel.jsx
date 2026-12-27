import { useCallback, useEffect, useState } from 'react'
import {
  Box, Typography, Paper, TextField, Button, CircularProgress, Divider
} from '@mui/material'
import { getTeamMessages, postTeamMessage } from '../../api/teamLeadApi'

function when(iso) {
  if (!iso) return ''
  const d = new Date(iso)
  return Number.isNaN(d.getTime()) ? ''
    : d.toLocaleString('en-GB', { day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit' })
}

/**
 * Team Message panel: a lead types a message to their whole team; the thread below shows
 * the history (newest first). Team members see the same thread read-only elsewhere.
 */
export default function TeamMessagePanel({ onError }) {
  const [messages, setMessages] = useState([])
  const [loading, setLoading] = useState(true)
  const [body, setBody] = useState('')
  const [sending, setSending] = useState(false)

  const load = useCallback(async () => {
    setLoading(true)
    try {
      const { data } = await getTeamMessages()
      setMessages(data)
    } catch {
      onError?.('Could not load team messages')
    } finally {
      setLoading(false)
    }
  }, [onError])

  useEffect(() => { load() }, [load])

  const send = async () => {
    const text = body.trim()
    if (!text) return
    setSending(true)
    try {
      await postTeamMessage(text)
      setBody('')
      await load()
    } catch (err) {
      onError?.(err.response?.data?.message || 'Could not send the message')
    } finally {
      setSending(false)
    }
  }

  return (
    <Paper variant="outlined" elevation={0} sx={{ borderRadius: 2, p: 2.5, display: 'flex', flexDirection: 'column', minHeight: 360 }}>
      <Typography fontWeight={700} sx={{ mb: 0.5 }}>Team Message</Typography>
      <Typography variant="caption" color="text.secondary" sx={{ mb: 2 }}>
        Send a message to your team
      </Typography>

      <Box sx={{ flex: 1, overflowY: 'auto', mb: 2 }}>
        {loading ? (
          <Box sx={{ display: 'flex', justifyContent: 'center', py: 4 }}><CircularProgress size={22} /></Box>
        ) : messages.length === 0 ? (
          <Typography variant="body2" color="text.secondary" sx={{ textAlign: 'center', py: 5 }}>
            No messages yet. Say hi! 👋
          </Typography>
        ) : (
          messages.map((m, i) => (
            <Box key={m.messageId}>
              {i > 0 && <Divider />}
              <Box sx={{ py: 1.2 }}>
                <Typography variant="body2">{m.body}</Typography>
                <Typography variant="caption" color="text.secondary">
                  {m.senderName || 'Team Lead'} · {when(m.createdAt)}
                </Typography>
              </Box>
            </Box>
          ))
        )}
      </Box>

      <Box sx={{ display: 'flex', gap: 1 }}>
        <TextField
          fullWidth size="small" placeholder="Type a message…"
          value={body} onChange={(e) => setBody(e.target.value)}
          onKeyDown={(e) => { if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); send() } }}
        />
        <Button variant="contained" disabled={sending || !body.trim()}
                sx={{ bgcolor: '#2f4a3c', '&:hover': { bgcolor: '#25392e' } }}
                onClick={send}>
          Send
        </Button>
      </Box>
    </Paper>
  )
}
