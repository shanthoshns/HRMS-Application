import { useEffect, useState } from 'react'
import {
  Dialog, DialogTitle, DialogContent, DialogActions, TextField, Button,
  Grid, Typography, IconButton, MenuItem, Alert
} from '@mui/material'
import CloseIcon from '@mui/icons-material/Close'

const emptyForm = {
  fullName: '', email: '', phone: '', departmentId: '', roleTitle: '', joiningDate: '',
  basicSalary: '', status: 'ACTIVE', managerId: '', accessRole: 'EMPLOYEE'
}

/**
 * Login roles HR can hand out. ADMIN is missing on purpose — it belongs to the very first
 * account only, and the backend rejects it here regardless of what the form sends.
 */
const ACCESS_ROLES = [
  { value: 'EMPLOYEE', label: 'Employee' },
  { value: 'TEAM_LEAD', label: 'Team Lead' },
  { value: 'HR', label: 'HR' }
]

const STATUSES = [
  { value: 'ACTIVE', label: 'Active' },
  { value: 'ON_LEAVE', label: 'On Leave' },
  { value: 'INACTIVE', label: 'Inactive' }
]

import { useAuth } from '../context/AuthContext'

export default function EmployeeFormModal({ open, onClose, onSubmit, departments, initialData, colleagues }) {
  const [form, setForm] = useState(emptyForm)
  const [error, setError] = useState('')
  const isEdit = Boolean(initialData)
  const { user } = useAuth()
  // An admin editing their own record has no one to report to, so the Reports-To
  // dropdown is hidden on their own profile.
  const isOwnRecord = isEdit && user?.email
    && initialData?.email?.toLowerCase() === user.email.toLowerCase()

  useEffect(() => {
    if (initialData) {
      setForm({
        fullName: initialData.fullName || '',
        email: initialData.email || '',
        phone: initialData.phone || '',
        departmentId: initialData.departmentId || '',
        roleTitle: initialData.roleTitle || '',
        joiningDate: initialData.joiningDate || '',
        basicSalary: initialData.basicSalary || '',
        status: initialData.status || 'ACTIVE',
        managerId: initialData.managerId ?? '',
        // Access role is set at creation; editing it happens through "Make TL".
        accessRole: initialData.teamLead ? 'TEAM_LEAD' : 'EMPLOYEE'
      })
    } else {
      setForm(emptyForm)
    }
    setError('')
  }, [initialData, open])

  const handleChange = (field) => (e) => setForm({ ...form, [field]: e.target.value })

  const handleSubmit = async () => {
    setError('')

    // Cheap client-side guard so obvious gaps don't need a server round trip.
    // The backend re-validates everything regardless.
    if (!form.fullName.trim() || !form.email.trim() || !form.departmentId
        || !form.roleTitle.trim() || !form.joiningDate) {
      setError('Full name, email, department, role and joining date are required.')
      return
    }
    if (form.basicSalary === '' || Number(form.basicSalary) < 0) {
      setError('Basic salary must be zero or more.')
      return
    }

    try {
      await onSubmit({
        ...form,
        departmentId: Number(form.departmentId),
        basicSalary: Number(form.basicSalary),
        // Status is only meaningful when editing; new employees default to ACTIVE server-side.
        status: isEdit ? form.status : undefined,
        // Only meaningful on create — that is when the login account is provisioned.
        accessRole: isEdit ? undefined : form.accessRole,
        managerId: form.managerId === '' ? null : Number(form.managerId)
      })
    } catch (err) {
      setError(err.response?.data?.message || 'Something went wrong. Please check the fields.')
    }
  }

  return (
    <Dialog open={open} onClose={onClose} maxWidth="sm" fullWidth>
      <DialogTitle sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <Typography fontWeight={700} variant="h6">{isEdit ? 'Edit Employee' : 'Add Employee'}</Typography>
        <IconButton onClick={onClose}><CloseIcon /></IconButton>
      </DialogTitle>
      <DialogContent dividers>
        {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
        {!isEdit && (
          <Alert severity="info" sx={{ mb: 2 }}>
            A login account is created automatically. The system generates a temporary
            password and emails it — you never set one yourself.
          </Alert>
        )}
        <Grid container spacing={2}>
          <Grid item xs={6}>
            <Typography variant="caption" fontWeight={600}>FULL NAME</Typography>
            <TextField fullWidth size="small" placeholder="John Doe" value={form.fullName}
                       onChange={handleChange('fullName')} sx={{ mt: 0.5 }} />
          </Grid>
          <Grid item xs={6}>
            <Typography variant="caption" fontWeight={600}>EMAIL</Typography>
            <TextField fullWidth size="small" placeholder="john@company.com" value={form.email}
                       onChange={handleChange('email')} sx={{ mt: 0.5 }} />
          </Grid>
          <Grid item xs={6}>
            <Typography variant="caption" fontWeight={600}>PHONE</Typography>
            <TextField fullWidth size="small" placeholder="+91 9876543210" value={form.phone}
                       onChange={handleChange('phone')} sx={{ mt: 0.5 }} />
          </Grid>
          <Grid item xs={6}>
            <Typography variant="caption" fontWeight={600}>DEPARTMENT</Typography>
            <TextField fullWidth select size="small" value={form.departmentId}
                       onChange={handleChange('departmentId')} sx={{ mt: 0.5 }}>
              {departments.map((d) => (
                <MenuItem key={d.departmentId} value={d.departmentId}>{d.name}</MenuItem>
              ))}
            </TextField>
          </Grid>
          <Grid item xs={6}>
            <Typography variant="caption" fontWeight={600}>ROLE</Typography>
            <TextField fullWidth size="small" placeholder="Employee" value={form.roleTitle}
                       onChange={handleChange('roleTitle')} sx={{ mt: 0.5 }} />
          </Grid>
          <Grid item xs={6}>
            <Typography variant="caption" fontWeight={600}>JOINING DATE</Typography>
            <TextField fullWidth size="small" type="date" value={form.joiningDate}
                       onChange={handleChange('joiningDate')} sx={{ mt: 0.5 }} />
          </Grid>
          <Grid item xs={isEdit ? 6 : 12}>
            <Typography variant="caption" fontWeight={600}>BASIC SALARY (₹)</Typography>
            <TextField fullWidth size="small" type="number" placeholder="50000" value={form.basicSalary}
                       onChange={handleChange('basicSalary')} sx={{ mt: 0.5 }} />
          </Grid>
          {!isEdit && (
            <Grid item xs={6}>
              <Typography variant="caption" fontWeight={600}>LOGIN ACCESS</Typography>
              <TextField fullWidth select size="small" value={form.accessRole}
                         onChange={handleChange('accessRole')} sx={{ mt: 0.5 }}
                         helperText="Which panel this person signs in to.">
                {ACCESS_ROLES.map((r) => (
                  <MenuItem key={r.value} value={r.value}>{r.label}</MenuItem>
                ))}
              </TextField>
            </Grid>
          )}
          {!isOwnRecord && (
          <Grid item xs={12}>
            <Typography variant="caption" fontWeight={600}>REPORTS TO (TEAM LEAD)</Typography>
            <TextField fullWidth select size="small" value={form.managerId}
                       onChange={handleChange('managerId')} sx={{ mt: 0.5 }}>
              <MenuItem value="">Not assigned</MenuItem>
              {(colleagues || []).filter((c) => c.teamLead).length === 0 && (
                <MenuItem value="" disabled>No team leads yet — mark one with "Make TL"</MenuItem>
              )}
              {(colleagues || [])
                .filter((c) => c.teamLead)
                .filter((c) => !isEdit || c.employeeId !== initialData?.employeeId)
                .map((c) => (
                  <MenuItem key={c.employeeId} value={c.employeeId}>
                    {c.fullName}{c.roleTitle ? ` · ${c.roleTitle}` : ''}
                  </MenuItem>
                ))}
            </TextField>
          </Grid>
          )}
          {isEdit && (
            <Grid item xs={6}>
              <Typography variant="caption" fontWeight={600}>STATUS</Typography>
              <TextField fullWidth select size="small" value={form.status}
                         onChange={handleChange('status')} sx={{ mt: 0.5 }}>
                {STATUSES.map((s) => (
                  <MenuItem key={s.value} value={s.value}>{s.label}</MenuItem>
                ))}
              </TextField>
            </Grid>
          )}
        </Grid>
      </DialogContent>
      <DialogActions sx={{ p: 2 }}>
        <Button onClick={onClose} variant="outlined">Cancel</Button>
        <Button onClick={handleSubmit} variant="contained" sx={{ bgcolor: '#2f2f2f', '&:hover': { bgcolor: '#000' } }}>
          {isEdit ? 'Update Employee' : 'Save Employee'}
        </Button>
      </DialogActions>
    </Dialog>
  )
}
