import { useEffect, useState } from 'react'
import { Box, Typography, Paper, CircularProgress, Alert, Chip, Grid, Rating } from '@mui/material'
import { getMyTasks, getMyReviews } from '../../api/employeeSelfApi'

function fmtDate(iso) {
  if (!iso) return ''
  const d = new Date(iso)
  return Number.isNaN(d.getTime()) ? '' : d.toLocaleDateString('en-GB', { day: '2-digit', month: 'short', year: 'numeric' })
}

const PRIORITY = {
  HIGH: { label: 'High', bg: '#fdecea', fg: '#b3261e' },
  MEDIUM: { label: 'Medium', bg: '#fff4e5', fg: '#a15c00' },
  LOW: { label: 'Low', bg: '#e6f4ea', fg: '#256a3d' }
}

const COLUMNS = [
  { key: 'TODO', title: 'To Do', match: (s) => s === 'TODO' || s === 'TO_DO' || s === 'PENDING' },
  { key: 'IN_PROGRESS', title: 'In Progress', match: (s) => s === 'IN_PROGRESS' || s === 'INPROGRESS' },
  { key: 'DONE', title: 'Done', match: (s) => s === 'DONE' || s === 'COMPLETED' }
]

function TaskCard({ t }) {
  const p = PRIORITY[t.priority] || { label: t.priority, bg: '#eee', fg: '#555' }
  return (
    <Paper variant="outlined" elevation={0} sx={{ borderRadius: 2, p: 1.5, mb: 1 }}>
      <Typography fontWeight={600} fontSize={14}>{t.title}</Typography>
      {t.projectName && (
        <Typography variant="caption" color="text.secondary" display="block">{t.projectName}</Typography>
      )}
      <Box sx={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', mt: 0.5 }}>
        {t.priority
          ? <Chip size="small" label={p.label} sx={{ bgcolor: p.bg, color: p.fg, fontWeight: 600 }} />
          : <span />}
        {t.dueDate && <Typography variant="caption" color="text.secondary">Due {fmtDate(t.dueDate)}</Typography>}
      </Box>
    </Paper>
  )
}

export default function EmployeeProjectPage() {
  const [tasks, setTasks] = useState([])
  const [reviews, setReviews] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let cancelled = false
    Promise.all([
      getMyTasks().then(({ data }) => { if (!cancelled) setTasks(data) }),
      getMyReviews().then(({ data }) => { if (!cancelled) setReviews(data) }).catch(() => {})
    ])
      .catch((err) => { if (!cancelled) setError(err.response?.data?.message || 'Could not load your project') })
      .finally(() => { if (!cancelled) setLoading(false) })
    return () => { cancelled = true }
  }, [])

  return (
    <Box>
      <Typography variant="h5" fontWeight={700}>My Project</Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
        Tasks assigned to you by your Manager or HR
      </Typography>

      {loading ? (
        <Box sx={{ display: 'flex', justifyContent: 'center', py: 6 }}><CircularProgress /></Box>
      ) : error ? (
        <Alert severity="error">{error}</Alert>
      ) : (
        <>
          {tasks.length === 0 ? (
            <Paper variant="outlined" elevation={0} sx={{ borderRadius: 2, p: 4, textAlign: 'center', mb: 3 }}>
              <Typography color="text.secondary">No tasks assigned to you yet.</Typography>
            </Paper>
          ) : (
            <Grid container spacing={2} sx={{ mb: 3 }}>
              {COLUMNS.map((col) => {
                const items = tasks.filter((t) => col.match(t.status))
                return (
                  <Grid item xs={12} md={4} key={col.key}>
                    <Paper variant="outlined" elevation={0} sx={{ borderRadius: 2, p: 2, bgcolor: '#f7f9f7' }}>
                      <Box sx={{ display: 'flex', justifyContent: 'space-between', mb: 1.5 }}>
                        <Typography fontWeight={700}>{col.title}</Typography>
                        <Chip size="small" label={items.length} />
                      </Box>
                      {items.length === 0
                        ? <Typography variant="caption" color="text.secondary">Nothing here.</Typography>
                        : items.map((t) => <TaskCard key={t.taskId} t={t} />)}
                    </Paper>
                  </Grid>
                )
              })}
            </Grid>
          )}

          {reviews.length > 0 && (
            <>
              <Typography fontWeight={700} sx={{ mb: 1.5 }}>Performance Reviews</Typography>
              <Box sx={{ display: 'flex', flexDirection: 'column', gap: 1.5 }}>
                {reviews.map((r) => (
                  <Paper key={r.reviewId} variant="outlined" elevation={0} sx={{ borderRadius: 2, p: 2 }}>
                    <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                      <Typography fontWeight={600}>{r.reviewCycle || 'Review'}</Typography>
                      <Rating value={r.rating || 0} max={5} readOnly size="small" />
                    </Box>
                    {r.comments && <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>{r.comments}</Typography>}
                    <Typography variant="caption" color="text.secondary">
                      {r.reviewerName ? `by ${r.reviewerName}` : ''}{r.createdAt ? ` · ${fmtDate(r.createdAt)}` : ''}
                    </Typography>
                  </Paper>
                ))}
              </Box>
            </>
          )}
        </>
      )}
    </Box>
  )
}
