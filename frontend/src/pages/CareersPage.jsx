import { useEffect, useState } from 'react'
import {
  Box, Typography, Button, Card, CardContent, Chip, Dialog, DialogTitle, DialogContent,
  DialogActions, TextField, CircularProgress, Snackbar, Alert, Divider
} from '@mui/material'
import { getOpenJobs, applyToJob } from '../api/careersApi'

const inr = (n) => `₹${Number(n).toLocaleString('en-IN')}`

function salaryText(job) {
  if (job.salaryMin != null && job.salaryMax != null) return `${inr(job.salaryMin)} – ${inr(job.salaryMax)}`
  if (job.salaryMin != null) return `From ${inr(job.salaryMin)}`
  if (job.salaryMax != null) return `Up to ${inr(job.salaryMax)}`
  return null
}

export default function CareersPage() {
  const [jobs, setJobs] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const [applyJob, setApplyJob] = useState(null)
  const [form, setForm] = useState({ name: '', email: '', phone: '', coverLetter: '', resume: null })
  const [submitting, setSubmitting] = useState(false)
  const [snackbar, setSnackbar] = useState({ open: false, message: '', severity: 'success' })

  const loadJobs = () => {
    setLoading(true)
    getOpenJobs()
      .then(({ data }) => setJobs(data))
      .catch(() => setError('Could not load open positions right now.'))
      .finally(() => setLoading(false))
  }

  useEffect(() => { loadJobs() }, [])

  const openApply = (job) => {
    setApplyJob(job)
    setForm({ name: '', email: '', phone: '', coverLetter: '', resume: null })
  }

  const handleSubmit = async () => {
    if (!form.name.trim() || !form.email.trim()) {
      setSnackbar({ open: true, message: 'Name and email are required', severity: 'error' })
      return
    }
    if (!form.resume) {
      setSnackbar({ open: true, message: 'Please attach your resume (PDF or Word)', severity: 'error' })
      return
    }
    setSubmitting(true)
    try {
      await applyToJob(applyJob.jobId, form)
      setSnackbar({ open: true, message: 'Application submitted successfully!', severity: 'success' })
      setApplyJob(null)
    } catch (err) {
      setSnackbar({
        open: true,
        message: err.response?.data?.message || 'Could not submit your application',
        severity: 'error'
      })
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <Box sx={{ minHeight: '100vh', bgcolor: '#f4f6f4' }}>
      {/* Header — this page is intentionally outside the admin panel */}
      <Box sx={{ bgcolor: '#2f4a3c', color: '#fff', px: { xs: 3, md: 8 }, py: 5 }}>
        <Typography variant="h4" fontWeight={800}>Meganar Technologies</Typography>
        <Typography sx={{ opacity: 0.85, mt: 0.5 }}>Careers — join our team</Typography>
      </Box>

      <Box sx={{ px: { xs: 2, md: 8 }, py: 4, maxWidth: 1000, mx: 'auto' }}>
        <Typography variant="h5" fontWeight={700} sx={{ mb: 2 }}>Open Positions</Typography>

        {loading && (
          <Box sx={{ display: 'flex', justifyContent: 'center', py: 6 }}><CircularProgress /></Box>
        )}
        {error && <Alert severity="error">{error}</Alert>}
        {!loading && !error && jobs.length === 0 && (
          <Typography color="text.secondary" sx={{ py: 6, textAlign: 'center' }}>
            There are no open positions right now. Please check back later.
          </Typography>
        )}

        <Box sx={{ display: 'grid', gap: 2 }}>
          {jobs.map((job) => (
            <Card key={job.jobId} variant="outlined" sx={{ borderRadius: 2 }}>
              <CardContent>
                <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 2, flexWrap: 'wrap' }}>
                  <Box>
                    <Typography variant="h6" fontWeight={700}>{job.title}</Typography>
                    <Box sx={{ display: 'flex', gap: 1, mt: 0.5, flexWrap: 'wrap' }}>
                      {job.departmentName && <Chip size="small" label={job.departmentName} />}
                      <Chip size="small" label={job.jobType} />
                      {job.location && <Chip size="small" variant="outlined" label={job.location} />}
                      {salaryText(job) && <Chip size="small" variant="outlined" label={salaryText(job)} />}
                    </Box>
                  </Box>
                  <Button variant="contained" sx={{ bgcolor: '#2f4a3c' }} onClick={() => openApply(job)}>
                    Apply
                  </Button>
                </Box>

                {job.description && (
                  <>
                    <Divider sx={{ my: 1.5 }} />
                    <Typography variant="subtitle2" fontWeight={700}>About the role</Typography>
                    <Typography variant="body2" color="text.secondary" sx={{ whiteSpace: 'pre-wrap' }}>
                      {job.description}
                    </Typography>
                  </>
                )}
                {job.requirements && (
                  <>
                    <Typography variant="subtitle2" fontWeight={700} sx={{ mt: 1.5 }}>Requirements</Typography>
                    <Typography variant="body2" color="text.secondary" sx={{ whiteSpace: 'pre-wrap' }}>
                      {job.requirements}
                    </Typography>
                  </>
                )}
              </CardContent>
            </Card>
          ))}
        </Box>
      </Box>

      {/* Apply dialog */}
      <Dialog open={Boolean(applyJob)} onClose={() => setApplyJob(null)} maxWidth="sm" fullWidth>
        <DialogTitle>Apply — {applyJob?.title}</DialogTitle>
        <DialogContent>
          <TextField
            label="Full Name" fullWidth margin="normal" required
            value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })}
          />
          <TextField
            label="Email" type="email" fullWidth margin="normal" required
            value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })}
          />
          <TextField
            label="Phone Number" fullWidth margin="normal"
            value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })}
          />
          <TextField
            label="Cover Letter (optional)" fullWidth margin="normal" multiline rows={3}
            value={form.coverLetter} onChange={(e) => setForm({ ...form, coverLetter: e.target.value })}
          />
          <Box sx={{ mt: 2 }}>
            <Typography variant="body2" fontWeight={600} sx={{ mb: 0.5 }}>Resume (PDF or Word) *</Typography>
            <Button variant="outlined" component="label">
              {form.resume ? form.resume.name : 'Choose file'}
              <input
                hidden
                type="file"
                accept=".pdf,.doc,.docx"
                onChange={(e) => setForm({ ...form, resume: e.target.files?.[0] || null })}
              />
            </Button>
          </Box>
        </DialogContent>
        <DialogActions sx={{ p: 2 }}>
          <Button onClick={() => setApplyJob(null)}>Cancel</Button>
          <Button variant="contained" sx={{ bgcolor: '#2f4a3c' }} onClick={handleSubmit} disabled={submitting}>
            {submitting ? 'Submitting…' : 'Submit Application'}
          </Button>
        </DialogActions>
      </Dialog>

      <Snackbar
        open={snackbar.open}
        autoHideDuration={4000}
        onClose={() => setSnackbar({ ...snackbar, open: false })}
        anchorOrigin={{ vertical: 'top', horizontal: 'center' }}
      >
        <Alert severity={snackbar.severity} onClose={() => setSnackbar({ ...snackbar, open: false })}>
          {snackbar.message}
        </Alert>
      </Snackbar>
    </Box>
  )
}
