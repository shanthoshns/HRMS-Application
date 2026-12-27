import { useCallback, useEffect, useState } from 'react'
import {
  Box, Typography, Grid, Paper, Button, Chip, LinearProgress, CircularProgress,
  Dialog, DialogTitle, DialogContent, DialogActions, TextField, MenuItem,
  Snackbar, Alert, IconButton, Select, Avatar
} from '@mui/material'
import DeleteIcon from '@mui/icons-material/DeleteOutline'
import {
  getBoard, createProject, deleteProject, createTask, moveTask, deleteTask, getMyTeam
} from '../../api/teamLeadApi'

const COLUMNS = [
  { key: 'TODO', label: 'To Do' },
  { key: 'IN_PROGRESS', label: 'In Progress' },
  { key: 'DONE', label: 'Done' }
]

const PRIORITIES = ['LOW', 'MEDIUM', 'HIGH']
const PROJECT_STATUSES = ['ON_TRACK', 'AT_RISK', 'COMPLETED']

const pretty = (v) =>
  v ? v.replace('_', ' ').toLowerCase().replace(/^./, (c) => c.toUpperCase()) : '—'

// Colours only ever inside sx, never on a `color` prop, with a fallback for anything unknown.
const PRIORITY_STYLE = {
  HIGH: { bgcolor: '#fdecea', color: '#c0392b' },
  MEDIUM: { bgcolor: '#fff3e0', color: '#a05a00' },
  LOW: { bgcolor: '#e6f4ea', color: '#2f4a3c' }
}
const STATUS_STYLE = {
  ON_TRACK: { bgcolor: '#e6f4ea', color: '#2f4a3c' },
  AT_RISK: { bgcolor: '#fdecea', color: '#c0392b' },
  COMPLETED: { bgcolor: '#e8eef7', color: '#1565c0' }
}
const styleOf = (map, key) => map[key] || { bgcolor: '#f0f0f0', color: '#666' }

const initials = (n) => (n ? n.trim().split(/\s+/).slice(0, 2).map((p) => p[0]).join('').toUpperCase() : '?')

export default function TlProjectBoardPage() {
  const [board, setBoard] = useState({ projects: [], tasksByStatus: {} })
  const [team, setTeam] = useState([])
  const [loading, setLoading] = useState(true)

  const [projectOpen, setProjectOpen] = useState(false)
  const [projectForm, setProjectForm] = useState({ name: '', deadline: '', priority: 'MEDIUM', status: 'ON_TRACK' })

  const [taskOpen, setTaskOpen] = useState(false)
  const [taskForm, setTaskForm] = useState({ projectId: '', title: '', assigneeId: '', priority: 'MEDIUM', status: 'TODO', dueDate: '' })

  const [saving, setSaving] = useState(false)
  const [snackbar, setSnackbar] = useState({ open: false, message: '', severity: 'success' })
  const notify = (message, severity = 'error') => setSnackbar({ open: true, message, severity })

  const load = useCallback(async () => {
    setLoading(true)
    try {
      const { data } = await getBoard()
      setBoard(data)
    } catch (err) {
      notify(err.response?.data?.message || 'Could not load the board')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    load()
    getMyTeam().then(({ data }) => setTeam(data)).catch(() => setTeam([]))
  }, [load])

  const handleCreateProject = async () => {
    if (!projectForm.name.trim()) { notify('Project name is required'); return }
    setSaving(true)
    try {
      await createProject({ ...projectForm, deadline: projectForm.deadline || null })
      notify('Project created', 'success')
      setProjectOpen(false)
      setProjectForm({ name: '', deadline: '', priority: 'MEDIUM', status: 'ON_TRACK' })
      await load()
    } catch (err) {
      notify(err.response?.data?.message || 'Could not create the project')
    } finally { setSaving(false) }
  }

  const handleCreateTask = async () => {
    if (!taskForm.projectId) { notify('Choose a project'); return }
    if (!taskForm.title.trim()) { notify('Task title is required'); return }
    setSaving(true)
    try {
      await createTask({
        ...taskForm,
        projectId: Number(taskForm.projectId),
        assigneeId: taskForm.assigneeId === '' ? null : Number(taskForm.assigneeId),
        dueDate: taskForm.dueDate || null
      })
      notify('Task created', 'success')
      setTaskOpen(false)
      setTaskForm({ projectId: '', title: '', assigneeId: '', priority: 'MEDIUM', status: 'TODO', dueDate: '' })
      await load()
    } catch (err) {
      notify(err.response?.data?.message || 'Could not create the task')
    } finally { setSaving(false) }
  }

  const handleMove = async (task, status) => {
    try {
      await moveTask(task.taskId, status)
      await load()
    } catch (err) {
      notify(err.response?.data?.message || 'Could not move the task')
    }
  }

  const removeProject = async (id) => {
    try { await deleteProject(id); notify('Project removed', 'success'); await load() }
    catch (err) { notify(err.response?.data?.message || 'Could not remove the project') }
  }

  const removeTask = async (id) => {
    try { await deleteTask(id); await load() }
    catch (err) { notify(err.response?.data?.message || 'Could not remove the task') }
  }

  return (
    <Box>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', flexWrap: 'wrap', gap: 1 }}>
        <Box>
          <Typography variant="h5" fontWeight={700}>Project Board</Typography>
          <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>Track all active projects</Typography>
        </Box>
        <Box sx={{ display: 'flex', gap: 1 }}>
          <Button variant="outlined" onClick={() => setTaskOpen(true)}
                  disabled={(board.projects || []).length === 0}>+ New Task</Button>
          <Button variant="contained" sx={{ bgcolor: '#2f4a3c' }} onClick={() => setProjectOpen(true)}>
            + New Project
          </Button>
        </Box>
      </Box>

      {loading && <Box sx={{ display: 'flex', justifyContent: 'center', py: 5 }}><CircularProgress size={26} /></Box>}

      {!loading && (board.projects || []).length === 0 && (
        <Paper variant="outlined" elevation={0} sx={{ p: 5, borderRadius: 2, textAlign: 'center', mb: 3 }}>
          <Typography color="text.secondary">No projects yet. Create one to start the board.</Typography>
        </Paper>
      )}

      <Grid container spacing={2} sx={{ mb: 3 }}>
        {(board.projects || []).map((p) => (
          <Grid item xs={12} sm={6} key={p.projectId}>
            <Paper variant="outlined" elevation={0} sx={{ p: 2.5, borderRadius: 2 }}>
              <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' }}>
                <Box>
                  <Typography fontWeight={700}>{p.name}</Typography>
                  <Typography fontSize={12} color="text.secondary">
                    Due: {p.deadline || '—'}
                  </Typography>
                </Box>
                <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
                  <Chip size="small" label={pretty(p.status)}
                        sx={{ fontWeight: 600, ...styleOf(STATUS_STYLE, p.status) }} />
                  <IconButton size="small" onClick={() => removeProject(p.projectId)}>
                    <DeleteIcon fontSize="small" />
                  </IconButton>
                </Box>
              </Box>
              <Typography fontSize={12} color="text.secondary" sx={{ mt: 1.5 }}>Progress</Typography>
              <LinearProgress variant="determinate" value={p.progress}
                              sx={{ height: 7, borderRadius: 4, my: 0.5 }} />
              <Box sx={{ display: 'flex', justifyContent: 'space-between' }}>
                <Typography fontSize={12} color="text.secondary">
                  {p.doneCount}/{p.taskCount} tasks
                </Typography>
                <Typography fontSize={12} fontWeight={700}>{p.progress}%</Typography>
              </Box>
            </Paper>
          </Grid>
        ))}
      </Grid>

      <Typography fontWeight={700} sx={{ mb: 1.5 }}>Task Kanban Board</Typography>
      <Grid container spacing={2}>
        {COLUMNS.map((col) => {
          const items = board.tasksByStatus?.[col.key] || []
          return (
            <Grid item xs={12} md={4} key={col.key}>
              <Paper variant="outlined" elevation={0} sx={{ p: 2, borderRadius: 2, bgcolor: '#fafafa', minHeight: 200 }}>
                <Box sx={{ display: 'flex', justifyContent: 'space-between', mb: 1.5 }}>
                  <Typography fontWeight={700} fontSize={14}>{col.label}</Typography>
                  <Chip size="small" label={items.length} sx={{ height: 20, fontSize: 11 }} />
                </Box>
                {items.length === 0 && (
                  <Typography fontSize={12.5} color="text.secondary" sx={{ py: 2, textAlign: 'center' }}>
                    Nothing here
                  </Typography>
                )}
                {items.map((t) => (
                  <Paper key={t.taskId} variant="outlined" elevation={0}
                         sx={{ p: 1.5, mb: 1, borderRadius: 1.5, bgcolor: '#fff' }}>
                    <Box sx={{ display: 'flex', justifyContent: 'space-between', gap: 1 }}>
                      <Typography fontSize={13} fontWeight={600}>{t.title}</Typography>
                      <IconButton size="small" onClick={() => removeTask(t.taskId)}>
                        <DeleteIcon sx={{ fontSize: 15 }} />
                      </IconButton>
                    </Box>
                    <Typography fontSize={11} color="text.secondary">{t.projectName}</Typography>
                    <Box sx={{ display: 'flex', alignItems: 'center', gap: 1, mt: 1, flexWrap: 'wrap' }}>
                      {t.assigneeName && (
                        <Chip size="small" avatar={<Avatar sx={{ fontSize: 10 }}>{initials(t.assigneeName)}</Avatar>}
                              label={t.assigneeName} sx={{ height: 24, fontSize: 11 }} />
                      )}
                      <Chip size="small" label={pretty(t.priority)}
                            sx={{ height: 22, fontSize: 11, fontWeight: 600, ...styleOf(PRIORITY_STYLE, t.priority) }} />
                    </Box>
                    <Select size="small" fullWidth value={t.status} sx={{ mt: 1, fontSize: 12 }}
                            onChange={(e) => handleMove(t, e.target.value)}>
                      {COLUMNS.map((c) => <MenuItem key={c.key} value={c.key}>{c.label}</MenuItem>)}
                    </Select>
                  </Paper>
                ))}
              </Paper>
            </Grid>
          )
        })}
      </Grid>

      {/* New Project */}
      <Dialog open={projectOpen} onClose={() => setProjectOpen(false)} maxWidth="xs" fullWidth>
        <DialogTitle>New Project</DialogTitle>
        <DialogContent>
          <TextField label="Project Name" fullWidth margin="normal" placeholder="e.g. Website Revamp"
                     value={projectForm.name} onChange={(e) => setProjectForm({ ...projectForm, name: e.target.value })} />
          <TextField label="Deadline" type="date" fullWidth margin="normal" InputLabelProps={{ shrink: true }}
                     value={projectForm.deadline} onChange={(e) => setProjectForm({ ...projectForm, deadline: e.target.value })} />
          <Box sx={{ display: 'flex', gap: 2 }}>
            <TextField select label="Priority" fullWidth margin="normal" value={projectForm.priority}
                       onChange={(e) => setProjectForm({ ...projectForm, priority: e.target.value })}>
              {PRIORITIES.map((p) => <MenuItem key={p} value={p}>{pretty(p)}</MenuItem>)}
            </TextField>
            <TextField select label="Status" fullWidth margin="normal" value={projectForm.status}
                       onChange={(e) => setProjectForm({ ...projectForm, status: e.target.value })}>
              {PROJECT_STATUSES.map((s) => <MenuItem key={s} value={s}>{pretty(s)}</MenuItem>)}
            </TextField>
          </Box>
        </DialogContent>
        <DialogActions sx={{ p: 2 }}>
          <Button onClick={() => setProjectOpen(false)}>Cancel</Button>
          <Button variant="contained" sx={{ bgcolor: '#2f4a3c' }} onClick={handleCreateProject} disabled={saving}>
            {saving ? 'Saving…' : '+ Create Project'}
          </Button>
        </DialogActions>
      </Dialog>

      {/* New Task */}
      <Dialog open={taskOpen} onClose={() => setTaskOpen(false)} maxWidth="xs" fullWidth>
        <DialogTitle>New Task</DialogTitle>
        <DialogContent>
          <TextField select label="Project" fullWidth margin="normal" value={taskForm.projectId}
                     onChange={(e) => setTaskForm({ ...taskForm, projectId: e.target.value })}>
            {(board.projects || []).map((p) => (
              <MenuItem key={p.projectId} value={p.projectId}>{p.name}</MenuItem>
            ))}
          </TextField>
          <TextField label="Task Title" fullWidth margin="normal" placeholder="e.g. Design new landing page"
                     value={taskForm.title} onChange={(e) => setTaskForm({ ...taskForm, title: e.target.value })} />
          <TextField select label="Assign To" fullWidth margin="normal" value={taskForm.assigneeId}
                     onChange={(e) => setTaskForm({ ...taskForm, assigneeId: e.target.value })}>
            <MenuItem value="">Unassigned</MenuItem>
            {team.map((m) => (
              <MenuItem key={m.employeeId} value={m.employeeId}>{m.fullName}</MenuItem>
            ))}
          </TextField>
          <Box sx={{ display: 'flex', gap: 2 }}>
            <TextField select label="Priority" fullWidth margin="normal" value={taskForm.priority}
                       onChange={(e) => setTaskForm({ ...taskForm, priority: e.target.value })}>
              {PRIORITIES.map((p) => <MenuItem key={p} value={p}>{pretty(p)}</MenuItem>)}
            </TextField>
            <TextField label="Due" type="date" fullWidth margin="normal" InputLabelProps={{ shrink: true }}
                       value={taskForm.dueDate} onChange={(e) => setTaskForm({ ...taskForm, dueDate: e.target.value })} />
          </Box>
        </DialogContent>
        <DialogActions sx={{ p: 2 }}>
          <Button onClick={() => setTaskOpen(false)}>Cancel</Button>
          <Button variant="contained" sx={{ bgcolor: '#2f4a3c' }} onClick={handleCreateTask} disabled={saving}>
            {saving ? 'Saving…' : '+ Create Task'}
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
