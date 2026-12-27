import { useEffect, useState } from 'react'
import {
  Box, Typography, Button, TextField, MenuItem, Dialog, DialogTitle, DialogContent,
  DialogActions, CircularProgress, Snackbar, Alert
} from '@mui/material'
import ApartmentIcon from '@mui/icons-material/ApartmentOutlined'
import { getDepartments, createDepartment, deleteDepartment, setDepartmentHead } from '../api/departmentApi'
import { getEmployeeLookup } from '../api/employeeApi'
import { refreshDashboard } from '../hooks/useDashboard'

export default function DepartmentsPage() {
  const [departments, setDepartments] = useState([])
  const [employees, setEmployees] = useState([])
  const [loading, setLoading] = useState(true)

  const [addOpen, setAddOpen] = useState(false)
  const [form, setForm] = useState({ name: '', headEmployeeId: '' })

  const [headDialog, setHeadDialog] = useState(null)   // { departmentId, name, headEmployeeId }
  const [removedDialog, setRemovedDialog] = useState(false)
  const [snackbar, setSnackbar] = useState({ open: false, message: '', severity: 'error' })
  const notify = (message, severity = 'error') => setSnackbar({ open: true, message, severity })

  const load = async () => {
    setLoading(true)
    try {
      const { data } = await getDepartments()
      setDepartments(data)
    } catch {
      notify('Failed to load departments')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    load()
    getEmployeeLookup().then(({ data }) => setEmployees(data)).catch(() => setEmployees([]))
  }, [])

  const handleAdd = async () => {
    if (!form.name.trim()) { notify('Department name is required'); return }
    try {
      await createDepartment({
        name: form.name.trim(),
        headEmployeeId: form.headEmployeeId === '' ? null : Number(form.headEmployeeId)
      })
      setForm({ name: '', headEmployeeId: '' })
      setAddOpen(false)
      await load()
      refreshDashboard()
    } catch (err) {
      notify(err.response?.data?.message || 'Failed to add department')
    }
  }

  const handleSetHead = async () => {
    try {
      await setDepartmentHead(
        headDialog.departmentId,
        headDialog.headEmployeeId === '' ? null : Number(headDialog.headEmployeeId)
      )
      setHeadDialog(null)
      await load()
    } catch (err) {
      notify(err.response?.data?.message || 'Failed to set head')
    }
  }

  const handleRemove = async (id) => {
    try {
      await deleteDepartment(id)
      await load()
      refreshDashboard()
      setRemovedDialog(true)
    } catch (err) {
      notify(err.response?.data?.message
        || 'Failed to remove department. It may still have employees assigned to it.')
    }
  }

  return (
    <Box>
      <Typography variant="h5" fontWeight={700}>Departments</Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>Manage company departments</Typography>

      <Box sx={{ bgcolor: '#fff', borderRadius: 2, p: 2.5 }}>
        <Box sx={{ display: 'flex', justifyContent: 'flex-end', mb: 2 }}>
          <Button variant="contained" sx={{ bgcolor: '#2f4a3c' }} onClick={() => setAddOpen(true)}>+ Add Department</Button>
        </Box>

        {loading ? (
          <Box sx={{ display: 'flex', justifyContent: 'center', py: 5 }}><CircularProgress size={26} /></Box>
        ) : departments.length === 0 ? (
          <Typography color="text.secondary" sx={{ py: 5, textAlign: 'center' }}>No departments yet.</Typography>
        ) : (
          <Box sx={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(200px, 1fr))', gap: 2 }}>
            {departments.map((d) => (
              <Box key={d.departmentId} sx={{ border: '1px solid #eee', borderRadius: 2, p: 2 }}>
                <ApartmentIcon sx={{ color: '#888', mb: 1 }} />
                <Typography fontWeight={700}>{d.name}</Typography>
                <Typography fontSize={13} color="text.secondary">
                  {d.employeeCount} {d.employeeCount === 1 ? 'employee' : 'employees'}
                </Typography>
                <Typography fontSize={13} color="text.secondary">
                  Head: {d.headName || 'Not assigned'}
                </Typography>
                <Box sx={{ display: 'flex', gap: 1, mt: 1.5 }}>
                  <Button size="small" variant="outlined"
                    onClick={() => setHeadDialog({ departmentId: d.departmentId, name: d.name, headEmployeeId: d.headEmployeeId ?? '' })}>
                    {d.headEmployeeId ? 'Change Head' : 'Set Head'}
                  </Button>
                  <Button size="small" variant="contained" color="error" onClick={() => handleRemove(d.departmentId)}>Remove</Button>
                </Box>
              </Box>
            ))}
          </Box>
        )}
      </Box>

      {/* Add department */}
      <Dialog open={addOpen} onClose={() => setAddOpen(false)} maxWidth="xs" fullWidth>
        <DialogTitle>Add Department</DialogTitle>
        <DialogContent>
          <TextField label="Department Name" placeholder="e.g. Operations" fullWidth margin="normal"
            value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
          <TextField select label="Head (optional)" fullWidth margin="normal"
            value={form.headEmployeeId} onChange={(e) => setForm({ ...form, headEmployeeId: e.target.value })}>
            <MenuItem value="">Not assigned</MenuItem>
            {employees.map((emp) => (
              <MenuItem key={emp.employeeId} value={emp.employeeId}>
                {emp.fullName}{emp.departmentName ? ` · ${emp.departmentName}` : ''}
              </MenuItem>
            ))}
          </TextField>
        </DialogContent>
        <DialogActions sx={{ p: 2 }}>
          <Button onClick={() => setAddOpen(false)}>Cancel</Button>
          <Button variant="contained" sx={{ bgcolor: '#2f4a3c' }} onClick={handleAdd}>Add Department</Button>
        </DialogActions>
      </Dialog>

      {/* Set / change head */}
      <Dialog open={Boolean(headDialog)} onClose={() => setHeadDialog(null)} maxWidth="xs" fullWidth>
        <DialogTitle>Head of {headDialog?.name}</DialogTitle>
        <DialogContent>
          <TextField select label="Department Head" fullWidth margin="normal"
            value={headDialog?.headEmployeeId ?? ''}
            onChange={(e) => setHeadDialog({ ...headDialog, headEmployeeId: e.target.value })}>
            <MenuItem value="">Not assigned</MenuItem>
            {employees
              // The head must belong to THIS department, so only its own members are listed.
              .filter((emp) => emp.departmentId === headDialog?.departmentId)
              .map((emp) => (
                <MenuItem key={emp.employeeId} value={emp.employeeId}>
                  {emp.fullName}{emp.roleTitle ? ` · ${emp.roleTitle}` : ''}
                </MenuItem>
              ))}
            {employees.filter((emp) => emp.departmentId === headDialog?.departmentId).length === 0 && (
              <MenuItem value="" disabled>No employees in this department yet</MenuItem>
            )}
          </TextField>
          <Typography fontSize={12} color="text.secondary" sx={{ mt: 1 }}>
            The head is linked to a real employee, so the name always stays accurate.
          </Typography>
        </DialogContent>
        <DialogActions sx={{ p: 2 }}>
          <Button onClick={() => setHeadDialog(null)}>Cancel</Button>
          <Button variant="contained" sx={{ bgcolor: '#2f4a3c' }} onClick={handleSetHead}>Save</Button>
        </DialogActions>
      </Dialog>

      <Dialog open={removedDialog} onClose={() => setRemovedDialog(false)}>
        <DialogTitle>Department</DialogTitle>
        <DialogContent><Typography>The Department removed successfully</Typography></DialogContent>
        <DialogActions sx={{ p: 2 }}>
          <Button variant="contained" sx={{ bgcolor: '#2f4a3c' }} onClick={() => setRemovedDialog(false)}>OK</Button>
        </DialogActions>
      </Dialog>

      <Snackbar open={snackbar.open} autoHideDuration={4000}
        onClose={() => setSnackbar({ ...snackbar, open: false })}
        anchorOrigin={{ vertical: 'top', horizontal: 'right' }}>
        <Alert severity={snackbar.severity} onClose={() => setSnackbar({ ...snackbar, open: false })}>
          {snackbar.message}
        </Alert>
      </Snackbar>
    </Box>
  )
}
