import { useCallback, useEffect, useState } from 'react'
import {
  Box, Typography, Button, Tabs, Tab, Table, TableHead, TableRow, TableCell, TableBody,
  Chip, Dialog, DialogTitle, DialogContent, DialogActions, TextField, MenuItem,
  CircularProgress, Snackbar, Alert, Select
} from '@mui/material'
import { getDepartments } from '../api/departmentApi'
import {
  getJobs, createJob, updateJob, closeJob, reopenJob, deleteJob,
  getApplicants, getPipeline, changeStage, scheduleInterview
} from '../api/recruitmentApi'
import { refreshDashboard } from '../hooks/useDashboard'

const JOB_TYPES = ['Full-time', 'Part-time', 'Contract', 'Internship']
const STAGES = ['APPLIED', 'SCREENING', 'INTERVIEW', 'OFFER', 'HIRED', 'REJECTED']
const INTERVIEW_TYPES = ['Phone', 'Video', 'In-person', 'Technical']

// Fixed column order for the pipeline board, matching the backend.
const PIPELINE_COLUMNS = ['APPLIED', 'SCREENING', 'INTERVIEW', 'OFFER', 'HIRED', 'REJECTED']

const stageStyle = (stage) => ({
  APPLIED: { bgcolor: '#f0f0f0', color: '#666' },
  SCREENING: { bgcolor: '#fff3e0', color: '#a05a00' },
  INTERVIEW: { bgcolor: '#e3f2fd', color: '#1565c0' },
  OFFER: { bgcolor: '#f3e5f5', color: '#7b1fa2' },
  HIRED: { bgcolor: '#e6f4ea', color: '#2f4a3c' },
  REJECTED: { bgcolor: '#fdecea', color: '#c0392b' }
}[stage] || { bgcolor: '#f0f0f0', color: '#666' })

const label = (s) => (s ? s.charAt(0) + s.slice(1).toLowerCase().replace('_', ' ') : '')

const emptyForm = {
  title: '', departmentId: '', jobType: 'Full-time',
  description: '', requirements: '', location: '', salaryMin: '', salaryMax: ''
}

export default function RecruitmentPage() {
  const [tab, setTab] = useState(0)

  const [departments, setDepartments] = useState([])
  const [jobs, setJobs] = useState([])
  const [applicants, setApplicants] = useState([])
  const [pipeline, setPipeline] = useState({})

  const [loadingJobs, setLoadingJobs] = useState(true)
  const [loadingApplicants, setLoadingApplicants] = useState(true)
  const [loadingPipeline, setLoadingPipeline] = useState(true)

  // Job posting modal (shared between create and edit).
  const [jobModalOpen, setJobModalOpen] = useState(false)
  const [editingJob, setEditingJob] = useState(null)
  const [form, setForm] = useState(emptyForm)
  const [saving, setSaving] = useState(false)

  // Schedule-interview modal.
  const [scheduleOpen, setScheduleOpen] = useState(false)
  const [scheduleTarget, setScheduleTarget] = useState(null)
  const [interviewForm, setInterviewForm] = useState({
    interviewDate: '', interviewTime: '', interviewType: 'Video', interviewer: '', notes: ''
  })

  const [snackbar, setSnackbar] = useState({ open: false, message: '', severity: 'success' })
  const notify = (message, severity = 'error') => setSnackbar({ open: true, message, severity })

  // ---- loaders ----
  const loadDepartments = useCallback(async () => {
    try {
      const { data } = await getDepartments()
      setDepartments(data)
    } catch {
      setDepartments([])
    }
  }, [])

  const loadJobs = useCallback(async () => {
    setLoadingJobs(true)
    try {
      const { data } = await getJobs()
      setJobs(data)
    } catch {
      notify('Failed to load job postings')
    } finally {
      setLoadingJobs(false)
    }
  }, [])

  const loadApplicants = useCallback(async () => {
    setLoadingApplicants(true)
    try {
      const { data } = await getApplicants()
      setApplicants(data)
    } catch {
      notify('Failed to load applicants')
    } finally {
      setLoadingApplicants(false)
    }
  }, [])

  const loadPipeline = useCallback(async () => {
    setLoadingPipeline(true)
    try {
      const { data } = await getPipeline()
      setPipeline(data)
    } catch {
      notify('Failed to load pipeline')
    } finally {
      setLoadingPipeline(false)
    }
  }, [])

  useEffect(() => { loadDepartments() }, [loadDepartments])
  useEffect(() => { loadJobs() }, [loadJobs])
  useEffect(() => { loadApplicants() }, [loadApplicants])
  useEffect(() => { loadPipeline() }, [loadPipeline])

  // ---- job posting create / edit ----
  const openCreate = () => {
    setEditingJob(null)
    setForm({ ...emptyForm, departmentId: departments[0]?.departmentId ?? '' })
    setJobModalOpen(true)
  }

  const openEdit = (job) => {
    setEditingJob(job)
    setForm({
      title: job.title || '',
      departmentId: job.departmentId ?? '',
      jobType: job.jobType || 'Full-time',
      description: job.description || '',
      requirements: job.requirements || '',
      location: job.location || '',
      salaryMin: job.salaryMin ?? '',
      salaryMax: job.salaryMax ?? ''
    })
    setJobModalOpen(true)
  }

  const handleSaveJob = async () => {
    if (!form.title.trim()) { notify('Job title is required'); return }
    if (!form.departmentId) { notify('Please choose a department'); return }
    setSaving(true)
    try {
      const payload = {
        title: form.title.trim(),
        departmentId: Number(form.departmentId),
        jobType: form.jobType,
        description: form.description || null,
        requirements: form.requirements || null,
        location: form.location || null,
        salaryMin: form.salaryMin === '' ? null : Number(form.salaryMin),
        salaryMax: form.salaryMax === '' ? null : Number(form.salaryMax)
      }
      if (editingJob) {
        await updateJob(editingJob.jobId, payload)
        notify('Job posting updated', 'success')
      } else {
        await createJob(payload)
        notify('Job posting created', 'success')
      }
      setJobModalOpen(false)
      await loadJobs()
      refreshDashboard()
    } catch (err) {
      notify(err.response?.data?.message || 'Failed to save job posting')
    } finally {
      setSaving(false)
    }
  }

  const handleToggleStatus = async (job) => {
    try {
      if (job.status === 'OPEN') {
        await closeJob(job.jobId)
        notify('Job closed', 'success')
      } else {
        await reopenJob(job.jobId)
        notify('Job reopened', 'success')
      }
      await loadJobs()
      refreshDashboard()
    } catch (err) {
      notify(err.response?.data?.message || 'Failed to update job status')
    }
  }

  // ---- applicant stage change ----
  const handleStageChange = async (applicant, stage) => {
    try {
      await changeStage(applicant.applicantId, stage)
      await Promise.all([loadApplicants(), loadPipeline(), loadJobs()])
      refreshDashboard()
    } catch (err) {
      notify(err.response?.data?.message || 'Failed to change stage')
    }
  }

  // ---- schedule interview ----
  const openSchedule = (applicant) => {
    setScheduleTarget(applicant)
    setInterviewForm({
      interviewDate: '', interviewTime: '', interviewType: 'Video', interviewer: '', notes: ''
    })
    setScheduleOpen(true)
  }

  const handleSchedule = async () => {
    if (!interviewForm.interviewDate) { notify('Interview date is required'); return }
    try {
      await scheduleInterview(scheduleTarget.applicantId, {
        interviewDate: interviewForm.interviewDate,
        interviewTime: interviewForm.interviewTime || null,
        interviewType: interviewForm.interviewType || null,
        interviewer: interviewForm.interviewer || null,
        notes: interviewForm.notes || null
      })
      notify('Interview scheduled', 'success')
      setScheduleOpen(false)
      await Promise.all([loadApplicants(), loadPipeline(), loadJobs()])
      refreshDashboard()
    } catch (err) {
      notify(err.response?.data?.message || 'Failed to schedule interview')
    }
  }

  return (
    <Box>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', flexWrap: 'wrap', gap: 1 }}>
        <Box>
          <Typography variant="h5" fontWeight={700}>Recruitment</Typography>
          <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
            Manage job postings, applicants &amp; interviews
          </Typography>
        </Box>
        <Button
          size="small"
          variant="text"
          onClick={() => window.open('/careers', '_blank', 'noopener')}
        >
          View public careers page ↗
        </Button>
      </Box>

      <Box sx={{ bgcolor: '#fff', borderRadius: 2, p: 2.5 }}>
        <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 1 }}>
          <Tabs value={tab} onChange={(e, v) => setTab(v)}>
            <Tab label="Job Postings" />
            <Tab label="Applicants" />
            <Tab label="Pipeline" />
          </Tabs>
          {tab === 0 && (
            <Button variant="contained" sx={{ bgcolor: '#2f4a3c' }} onClick={openCreate}>
              + New Job Posting
            </Button>
          )}
        </Box>

        {/* -------------------------------------------------- Job Postings */}
        {tab === 0 && (
          loadingJobs ? (
            <Box sx={{ display: 'flex', justifyContent: 'center', py: 5 }}><CircularProgress size={26} /></Box>
          ) : jobs.length === 0 ? (
            <Typography color="text.secondary" sx={{ py: 5, textAlign: 'center' }}>
              No job postings yet.
            </Typography>
          ) : (
            <Table>
              <TableBody>
                {jobs.map((j) => (
                  <TableRow key={j.jobId} hover>
                    <TableCell>
                      <Typography fontWeight={600}>{j.title}</Typography>
                      <Typography fontSize={12} color="text.secondary">
                        {(j.departmentName || 'No department')} · {j.jobType}
                      </Typography>
                    </TableCell>
                    <TableCell>{j.applicantCount} Applicants</TableCell>
                    <TableCell>{j.interviewCount} Interviews</TableCell>
                    <TableCell>
                      <Chip
                        size="small"
                        label={j.status === 'OPEN' ? 'Open' : 'Closed'}
                        sx={j.status === 'OPEN'
                          ? { bgcolor: '#eef2ee', color: '#2f4a3c' }
                          : { bgcolor: '#f0f0f0', color: '#666' }}
                      />
                    </TableCell>
                    <TableCell align="right">
                      <Button size="small" variant="outlined" sx={{ mr: 1 }} onClick={() => openEdit(j)}>
                        Edit
                      </Button>
                      <Button
                        size="small"
                        variant="contained"
                        color="error"
                        onClick={() => handleToggleStatus(j)}
                      >
                        {j.status === 'OPEN' ? 'Close' : 'Reopen'}
                      </Button>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )
        )}

        {/* --------------------------------------------------- Applicants */}
        {tab === 1 && (
          loadingApplicants ? (
            <Box sx={{ display: 'flex', justifyContent: 'center', py: 5 }}><CircularProgress size={26} /></Box>
          ) : applicants.length === 0 ? (
            <Typography color="text.secondary" sx={{ py: 5, textAlign: 'center' }}>
              No applicants yet.
            </Typography>
          ) : (
            <Table>
              <TableHead>
                <TableRow>
                  <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>NAME</TableCell>
                  <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>EMAIL</TableCell>
                  <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>POSITION</TableCell>
                  <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>STAGE</TableCell>
                  <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>DATE</TableCell>
                  <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>ACTIONS</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {applicants.map((a) => (
                  <TableRow key={a.applicantId} hover>
                    <TableCell>{a.name}</TableCell>
                    <TableCell>{a.email}</TableCell>
                    <TableCell>{a.position}</TableCell>
                    <TableCell>
                      <Select
                        size="small"
                        value={a.stage}
                        onChange={(e) => handleStageChange(a, e.target.value)}
                        renderValue={(v) => (
                          <Chip size="small" label={label(v)} sx={{ fontWeight: 600, ...stageStyle(v) }} />
                        )}
                        sx={{ '& .MuiSelect-select': { py: 0.5 } }}
                      >
                        {STAGES.map((s) => (
                          <MenuItem key={s} value={s}>{label(s)}</MenuItem>
                        ))}
                      </Select>
                    </TableCell>
                    <TableCell>{a.appliedDate}</TableCell>
                    <TableCell>
                      <Button size="small" variant="outlined" onClick={() => openSchedule(a)}>
                        Schedule
                      </Button>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )
        )}

        {/* ----------------------------------------------------- Pipeline */}
        {tab === 2 && (
          loadingPipeline ? (
            <Box sx={{ display: 'flex', justifyContent: 'center', py: 5 }}><CircularProgress size={26} /></Box>
          ) : (
            <Box sx={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(190px, 1fr))', gap: 2 }}>
              {PIPELINE_COLUMNS.map((stage) => {
                const items = pipeline[stage] || []
                return (
                  <Box key={stage} sx={{ border: '1px solid #eee', borderRadius: 2, p: 1.5, bgcolor: '#fafafa' }}>
                    <Typography fontWeight={700} fontSize={13} sx={{ mb: 1 }}>
                      {label(stage)}{' '}
                      <Chip size="small" label={items.length} sx={{ ml: 0.5, height: 18, fontSize: 11 }} />
                    </Typography>
                    {items.map((a) => (
                      <Box key={a.applicantId} sx={{ bgcolor: '#fff', border: '1px solid #eee', borderRadius: 1.5, p: 1.2, mb: 1 }}>
                        <Typography fontSize={13} fontWeight={600}>{a.name}</Typography>
                        <Typography fontSize={11} color="text.secondary">{a.position}</Typography>
                      </Box>
                    ))}
                  </Box>
                )
              })}
            </Box>
          )
        )}
      </Box>

      {/* ------------------------------------------- Job posting modal */}
      <Dialog open={jobModalOpen} onClose={() => setJobModalOpen(false)} maxWidth="sm" fullWidth>
        <DialogTitle>{editingJob ? 'Edit Job Posting' : 'New Job Posting'}</DialogTitle>
        <DialogContent>
          <TextField
            label="Job Title" placeholder="e.g. Senior Developer" fullWidth margin="normal"
            value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })}
          />
          <Box sx={{ display: 'flex', gap: 2 }}>
            <TextField
              select label="Department" fullWidth margin="normal"
              value={form.departmentId}
              onChange={(e) => setForm({ ...form, departmentId: e.target.value })}
            >
              {departments.length === 0 && <MenuItem value="" disabled>No departments</MenuItem>}
              {departments.map((d) => (
                <MenuItem key={d.departmentId} value={d.departmentId}>{d.name}</MenuItem>
              ))}
            </TextField>
            <TextField
              select label="Type" fullWidth margin="normal"
              value={form.jobType} onChange={(e) => setForm({ ...form, jobType: e.target.value })}
            >
              {JOB_TYPES.map((t) => (<MenuItem key={t} value={t}>{t}</MenuItem>))}
            </TextField>
          </Box>
          <TextField
            label="Location" placeholder="e.g. Coimbatore / Remote" fullWidth margin="normal"
            value={form.location} onChange={(e) => setForm({ ...form, location: e.target.value })}
          />
          <Box sx={{ display: 'flex', gap: 2 }}>
            <TextField
              label="Salary Min (₹)" type="number" fullWidth margin="normal"
              value={form.salaryMin} onChange={(e) => setForm({ ...form, salaryMin: e.target.value })}
            />
            <TextField
              label="Salary Max (₹)" type="number" fullWidth margin="normal"
              value={form.salaryMax} onChange={(e) => setForm({ ...form, salaryMax: e.target.value })}
            />
          </Box>
          <TextField
            label="Description" placeholder="Describe the role..." fullWidth margin="normal" multiline rows={3}
            value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })}
          />
          <TextField
            label="Requirements" placeholder="Skills, experience, qualifications..." fullWidth margin="normal" multiline rows={3}
            value={form.requirements} onChange={(e) => setForm({ ...form, requirements: e.target.value })}
          />
        </DialogContent>
        <DialogActions sx={{ p: 2 }}>
          <Button onClick={() => setJobModalOpen(false)}>Cancel</Button>
          <Button variant="contained" sx={{ bgcolor: '#2f4a3c' }} onClick={handleSaveJob} disabled={saving}>
            {saving ? 'Saving…' : editingJob ? 'Update Job' : '+ Post Job'}
          </Button>
        </DialogActions>
      </Dialog>

      {/* ------------------------------------------- Schedule modal */}
      <Dialog open={scheduleOpen} onClose={() => setScheduleOpen(false)} maxWidth="xs" fullWidth>
        <DialogTitle>Schedule Interview{scheduleTarget ? ` — ${scheduleTarget.name}` : ''}</DialogTitle>
        <DialogContent>
          <Box sx={{ display: 'flex', gap: 2 }}>
            <TextField
              label="Date" type="date" fullWidth margin="normal" InputLabelProps={{ shrink: true }}
              value={interviewForm.interviewDate}
              onChange={(e) => setInterviewForm({ ...interviewForm, interviewDate: e.target.value })}
            />
            <TextField
              label="Time" type="time" fullWidth margin="normal" InputLabelProps={{ shrink: true }}
              value={interviewForm.interviewTime}
              onChange={(e) => setInterviewForm({ ...interviewForm, interviewTime: e.target.value })}
            />
          </Box>
          <TextField
            select label="Type" fullWidth margin="normal"
            value={interviewForm.interviewType}
            onChange={(e) => setInterviewForm({ ...interviewForm, interviewType: e.target.value })}
          >
            {INTERVIEW_TYPES.map((t) => (<MenuItem key={t} value={t}>{t}</MenuItem>))}
          </TextField>
          <TextField
            label="Interviewer" placeholder="e.g. Priya (Engineering Lead)" fullWidth margin="normal"
            value={interviewForm.interviewer}
            onChange={(e) => setInterviewForm({ ...interviewForm, interviewer: e.target.value })}
          />
          <TextField
            label="Notes" fullWidth margin="normal" multiline rows={2}
            value={interviewForm.notes}
            onChange={(e) => setInterviewForm({ ...interviewForm, notes: e.target.value })}
          />
        </DialogContent>
        <DialogActions sx={{ p: 2 }}>
          <Button onClick={() => setScheduleOpen(false)}>Cancel</Button>
          <Button variant="contained" sx={{ bgcolor: '#2f4a3c' }} onClick={handleSchedule}>Schedule</Button>
        </DialogActions>
      </Dialog>

      <Snackbar
        open={snackbar.open}
        autoHideDuration={3500}
        onClose={() => setSnackbar({ ...snackbar, open: false })}
        anchorOrigin={{ vertical: 'top', horizontal: 'right' }}
      >
        <Alert severity={snackbar.severity} onClose={() => setSnackbar({ ...snackbar, open: false })}>
          {snackbar.message}
        </Alert>
      </Snackbar>
    </Box>
  )
}
