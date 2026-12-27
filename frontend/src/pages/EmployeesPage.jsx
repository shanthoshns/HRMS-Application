import { useCallback, useEffect, useState } from 'react'
import {
  Box, Typography, TextField, Button, Table, TableHead, TableRow, TableCell,
  TableBody, Avatar, Chip, Snackbar, Alert, Dialog, DialogTitle, DialogContent,
  DialogActions, MenuItem, TablePagination, CircularProgress, Tooltip
} from '@mui/material'
import AddIcon from '@mui/icons-material/Add'
import {
  getEmployees, createEmployee, updateEmployee, deleteEmployee, resendCredentials
} from '../api/employeeApi'
import { getDepartments } from '../api/departmentApi'
import { getEmployeeLookup, setTeamLead } from '../api/employeeApi'
import EmployeeFormModal from '../components/EmployeeFormModal'
import EmployeeViewModal from '../components/EmployeeViewModal'
import { refreshDashboard } from '../hooks/useDashboard'

const STATUS_OPTIONS = [
  { value: '', label: 'All Statuses' },
  { value: 'ACTIVE', label: 'Active' },
  { value: 'ON_LEAVE', label: 'On Leave' },
  { value: 'INACTIVE', label: 'Inactive' }
]

export default function EmployeesPage() {
  const [employees, setEmployees] = useState([])
  const [departments, setDepartments] = useState([])
  const [colleagues, setColleagues] = useState([])
  const [loading, setLoading] = useState(true)

  // Search + filters + pagination — all resolved server-side.
  const [search, setSearch] = useState('')
  const [departmentId, setDepartmentId] = useState('')
  const [status, setStatus] = useState('')
  const [page, setPage] = useState(0)
  const [rowsPerPage, setRowsPerPage] = useState(10)
  const [totalElements, setTotalElements] = useState(0)

  const [formOpen, setFormOpen] = useState(false)
  const [editingEmployee, setEditingEmployee] = useState(null)

  const [viewOpen, setViewOpen] = useState(false)
  const [viewingEmployee, setViewingEmployee] = useState(null)

  const [deleteTarget, setDeleteTarget] = useState(null)
  const [deleteConfirmOpen, setDeleteConfirmOpen] = useState(false)

  const [snackbar, setSnackbar] = useState({ open: false, message: '', severity: 'success' })

  const loadEmployees = useCallback(async () => {
    setLoading(true)
    try {
      const { data } = await getEmployees({
        search, departmentId, status, page, size: rowsPerPage
      })
      setEmployees(data.content)
      setTotalElements(data.totalElements)

      // If a delete emptied the last page, step back so the user isn't stranded.
      if (data.content.length === 0 && data.totalElements > 0 && page > 0) {
        setPage(Math.max(0, data.totalPages - 1))
      }
    } catch {
      setSnackbar({ open: true, message: 'Failed to load employees', severity: 'error' })
    } finally {
      setLoading(false)
    }
  }, [search, departmentId, status, page, rowsPerPage])

  const loadDepartments = async () => {
    try {
      const { data } = await getDepartments()
      setDepartments(data)
    } catch {
      setDepartments([])
    }
  }

  useEffect(() => {
    loadDepartments()
    // Full roster powers the "Reports To" dropdown (any employee can be a lead).
    getEmployeeLookup().then(({ data }) => setColleagues(data)).catch(() => setColleagues([]))
  }, [])

  // Debounced so typing in the search box doesn't fire a request per keystroke.
  useEffect(() => {
    const timeout = setTimeout(loadEmployees, 300)
    return () => clearTimeout(timeout)
  }, [loadEmployees])

  // Any filter change invalidates the current page number.
  const resetToFirstPage = () => setPage(0)

  const openAddForm = () => {
    setEditingEmployee(null)
    setFormOpen(true)
  }

  const openEditForm = (emp) => {
    setEditingEmployee(emp)
    setFormOpen(true)
  }

  const handleFormSubmit = async (payload) => {
    if (editingEmployee) {
      await updateEmployee(editingEmployee.employeeId, payload)
      setSnackbar({ open: true, message: 'Employee updated successfully', severity: 'success' })
    } else {
      const { data } = await createEmployee(payload)
      /*
       * The account can be created successfully while the credentials email fails, so the
       * message comes from the server rather than being assumed here.
       */
      setSnackbar({
        open: true,
        message: data?.warning || data?.message
          || "Employee created successfully. Login credentials have been sent to the employee's email.",
        severity: data?.credentialsEmailed === false ? 'warning' : 'success'
      })
      // Jump to the first page so the new row (sorted newest-first) is visible.
      setPage(0)
    }
    setFormOpen(false)
    await loadEmployees()
    await loadDepartments()   // department headcounts moved
    refreshDashboard()
  }

  /** Re-issues a temporary password and emails it again (e.g. after a delivery failure). */
  const handleResendCredentials = async (emp) => {
    try {
      const { data } = await resendCredentials(emp.employeeId)
      setSnackbar({
        open: true,
        message: data?.message || `New login credentials have been sent to ${emp.email}.`,
        severity: 'success'
      })
    } catch (err) {
      setSnackbar({
        open: true,
        message: err.response?.data?.message || 'Could not resend the credentials email.',
        severity: 'error'
      })
    }
  }

  const openView = (emp) => {
    setViewingEmployee(emp)
    setViewOpen(true)
  }

  const confirmDelete = (emp) => {
    setDeleteTarget(emp)
    setDeleteConfirmOpen(true)
  }

  /** Promote/demote a team lead straight from the Employees table. */
  const handleToggleTeamLead = async (emp) => {
    try {
      await setTeamLead(emp.employeeId, !emp.teamLead)
      setSnackbar({
        open: true,
        message: emp.teamLead
          ? `${emp.fullName} is no longer a team lead`
          : `${emp.fullName} is now a team lead`,
        severity: 'success'
      })
      await loadEmployees()
      const { data } = await getEmployeeLookup()
      setColleagues(data)
    } catch (err) {
      setSnackbar({
        open: true,
        message: err.response?.data?.message || 'Could not update team lead status',
        severity: 'error'
      })
    }
  }

  const handleDelete = async () => {
    try {
      await deleteEmployee(deleteTarget.employeeId)
      setSnackbar({ open: true, message: 'The employee was deleted successfully', severity: 'success' })
      await loadEmployees()
      await loadDepartments()
      refreshDashboard()
    } catch (err) {
      setSnackbar({
        open: true,
        message: err.response?.data?.message || 'Failed to delete employee',
        severity: 'error'
      })
    } finally {
      setDeleteConfirmOpen(false)
      setDeleteTarget(null)
    }
  }

  const statusColor = (value) => {
    if (value === 'ACTIVE') return { bgcolor: '#eef2ee', color: '#2f4a3c' }
    if (value === 'ON_LEAVE') return { bgcolor: '#fff3e0', color: '#a05a00' }
    return { bgcolor: '#f0f0f0', color: '#666' }
  }

  return (
    <Box>
      <Typography variant="h5" fontWeight={700} sx={{ mb: 3 }}>Employees</Typography>

      <Box sx={{ bgcolor: '#fff', borderRadius: 2, p: 2.5 }}>
        <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 2, gap: 2, flexWrap: 'wrap' }}>
          <Box sx={{ display: 'flex', alignItems: 'center', gap: 2, flexWrap: 'wrap' }}>
            <Typography fontWeight={700}>All Employees</Typography>
            <TextField
              size="small"
              placeholder="Search..."
              value={search}
              onChange={(e) => { setSearch(e.target.value); resetToFirstPage() }}
            />
            <TextField
              select
              size="small"
              value={departmentId}
              onChange={(e) => { setDepartmentId(e.target.value); resetToFirstPage() }}
              sx={{ minWidth: 160 }}
            >
              <MenuItem value="">All Departments</MenuItem>
              {departments.map((d) => (
                <MenuItem key={d.departmentId} value={d.departmentId}>{d.name}</MenuItem>
              ))}
            </TextField>
            <TextField
              select
              size="small"
              value={status}
              onChange={(e) => { setStatus(e.target.value); resetToFirstPage() }}
              sx={{ minWidth: 150 }}
            >
              {STATUS_OPTIONS.map((o) => (
                <MenuItem key={o.value} value={o.value}>{o.label}</MenuItem>
              ))}
            </TextField>
          </Box>
          <Button
            variant="contained"
            startIcon={<AddIcon />}
            onClick={openAddForm}
            sx={{ bgcolor: '#2f2f2f', '&:hover': { bgcolor: '#000' } }}
          >
            Add Employee
          </Button>
        </Box>

        <Table>
          <TableHead>
            <TableRow>
              <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>EMPLOYEE</TableCell>
              <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>DEPARTMENT</TableCell>
              <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>ROLE</TableCell>
              <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>JOINING DATE</TableCell>
              <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>STATUS</TableCell>
              <TableCell sx={{ fontWeight: 700, fontSize: 12, color: '#888' }}>ACTIONS</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {loading && (
              <TableRow>
                <TableCell colSpan={6} align="center" sx={{ py: 4 }}>
                  <CircularProgress size={24} />
                </TableCell>
              </TableRow>
            )}
            {!loading && employees.length === 0 && (
              <TableRow>
                <TableCell colSpan={6} align="center" sx={{ py: 4, color: '#999' }}>
                  No employees found.
                </TableCell>
              </TableRow>
            )}
            {!loading && employees.map((emp) => (
              <TableRow key={emp.employeeId} hover>
                <TableCell>
                  <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.5 }}>
                    <Avatar sx={{ width: 32, height: 32, bgcolor: '#e0e0e0', color: '#555', fontSize: 13 }}>
                      {emp.fullName?.[0]?.toUpperCase()}
                    </Avatar>
                    <Box>
                      <Typography fontSize={14} fontWeight={600}>{emp.fullName}</Typography>
                      <Typography fontSize={12} color="text.secondary">{emp.email}</Typography>
                    </Box>
                  </Box>
                </TableCell>
                <TableCell>{emp.departmentName}</TableCell>
                <TableCell>{emp.roleTitle}</TableCell>
                <TableCell>{emp.joiningDate}</TableCell>
                <TableCell>
                  <Chip size="small" label={emp.status?.replace('_', ' ')} sx={{ ...statusColor(emp.status), fontWeight: 600 }} />
                </TableCell>
                <TableCell sx={{ whiteSpace: 'nowrap' }}>
                  <Box sx={{ display: 'flex', flexWrap: 'nowrap', gap: 1, alignItems: 'center' }}>
                  <Button size="small" variant="outlined" onClick={() => openView(emp)}>View</Button>
                  <Button size="small" variant="outlined" onClick={() => openEditForm(emp)}>Edit</Button>
                  <Button
                    size="small"
                    variant={emp.teamLead ? 'contained' : 'outlined'}
                    sx={{ ...(emp.teamLead
                      ? { bgcolor: '#2f4a3c', '&:hover': { bgcolor: '#1f3327' } }
                      : {}) }}
                    onClick={() => handleToggleTeamLead(emp)}
                  >
                    {emp.teamLead ? 'TL ✓' : 'Make TL'}
                  </Button>
                  <Tooltip title="Email a new temporary password">
                    <Button size="small" variant="outlined"
                            onClick={() => handleResendCredentials(emp)}>
                      Resend
                    </Button>
                  </Tooltip>
                  <Button size="small" variant="contained" color="error" onClick={() => confirmDelete(emp)}>Del</Button>
                  </Box>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>

        <TablePagination
          component="div"
          count={totalElements}
          page={page}
          onPageChange={(_, newPage) => setPage(newPage)}
          rowsPerPage={rowsPerPage}
          onRowsPerPageChange={(e) => {
            setRowsPerPage(parseInt(e.target.value, 10))
            setPage(0)
          }}
          rowsPerPageOptions={[5, 10, 25, 50]}
        />
      </Box>

      <EmployeeFormModal
        open={formOpen}
        onClose={() => setFormOpen(false)}
        onSubmit={handleFormSubmit}
        departments={departments}
        colleagues={colleagues}
        initialData={editingEmployee}
      />

      <EmployeeViewModal
        open={viewOpen}
        onClose={() => setViewOpen(false)}
        employee={viewingEmployee}
      />

      <Dialog open={deleteConfirmOpen} onClose={() => setDeleteConfirmOpen(false)}>
        <DialogTitle>Delete the employee</DialogTitle>
        <DialogContent>
          <Typography>
            Are you sure you want to delete {deleteTarget?.fullName}? This action cannot be undone.
          </Typography>
          <Typography variant="body2" color="text.secondary" sx={{ mt: 1.5 }}>
            Their attendance, leave, payroll and request records will be removed as well.
          </Typography>
        </DialogContent>
        <DialogActions sx={{ p: 2 }}>
          <Button onClick={() => setDeleteConfirmOpen(false)} variant="outlined">Cancel</Button>
          <Button onClick={handleDelete} variant="contained" color="error">Delete</Button>
        </DialogActions>
      </Dialog>

      <Snackbar
        open={snackbar.open}
        autoHideDuration={3000}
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
