import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom'
import { ThemeProvider, createTheme, CssBaseline } from '@mui/material'
import { AuthProvider } from './context/AuthContext'
import ProtectedRoute from './components/ProtectedRoute'
import { ADMIN_ROLES, TEAM_LEAD_ROLES, EMPLOYEE_ROLES } from './utils/roles'
import EmployeeLayout from './components/EmployeeLayout'
import EmployeeProfilePage from './pages/employee/EmployeeProfilePage'
import EmployeeNotificationsPage from './pages/employee/EmployeeNotificationsPage'
import EmployeeAttendancePage from './pages/employee/EmployeeAttendancePage'
import EmployeeLeavesPage from './pages/employee/EmployeeLeavesPage'
import EmployeeSalaryPage from './pages/employee/EmployeeSalaryPage'
import EmployeeProjectPage from './pages/employee/EmployeeProjectPage'
import MyRequestsPage from './pages/employee/MyRequestsPage'
import AdminLayout from './components/AdminLayout'
import LoginPage from './pages/LoginPage'
import SignupPage from './pages/SignupPage'
import CareersPage from './pages/CareersPage'
import ForgotPasswordPage from './pages/ForgotPasswordPage'
import ChangePasswordPage from './pages/ChangePasswordPage'
import TeamLeadLayout from './components/TeamLeadLayout'
import TlDashboardPage from './pages/teamlead/TlDashboardPage'
import TlMyTeamPage from './pages/teamlead/TlMyTeamPage'
import TlLeaveRequestsPage from './pages/teamlead/TlLeaveRequestsPage'
import TlProjectBoardPage from './pages/teamlead/TlProjectBoardPage'
import TlPerformanceReviewsPage from './pages/teamlead/TlPerformanceReviewsPage'
import TlAnnouncementsPage from './pages/teamlead/TlAnnouncementsPage'
import TlTimesheetsPage from './pages/teamlead/TlTimesheetsPage'
import DashboardPage from './pages/DashboardPage'
import EmployeesPage from './pages/EmployeesPage'
import AttendancePage from './pages/AttendancePage'
import LeaveRequestsPage from './pages/LeaveRequestsPage'
import PayrollPage from './pages/PayrollPage'
import DepartmentsPage from './pages/DepartmentsPage'
import RecruitmentPage from './pages/RecruitmentPage'
import PolicyDocumentsPage from './pages/PolicyDocumentsPage'
import ReportsPage from './pages/ReportsPage'
import EmployeeRequestsPage from './pages/EmployeeRequestsPage'
import NotificationsPage from './pages/NotificationsPage'

const theme = createTheme({
  palette: {
    primary: { main: '#2f4a3c' }
  },
  typography: {
    fontFamily: '"Inter", "Segoe UI", Roboto, Arial, sans-serif'
  },
  shape: { borderRadius: 8 }
})

export default function App() {
  return (
    <ThemeProvider theme={theme}>
      <CssBaseline />
      <AuthProvider>
        <BrowserRouter>
          <Routes>
            <Route path="/login" element={<LoginPage />} />
            <Route path="/signup" element={<SignupPage />} />
            <Route path="/careers" element={<CareersPage />} />
            <Route path="/forgot-password" element={<ForgotPasswordPage />} />
            {/*
              Signed-in but deliberately outside ProtectedRoute's role gates: a user on a
              temporary password is bounced here from everywhere else, so guarding it with
              the same rules would create a redirect loop.
            */}
            <Route path="/change-password" element={<ChangePasswordPage />} />

            {/* Team Lead / Project Manager panel — same login, same database as HR/Admin */}
            <Route
              path="/emp"
              element={
                <ProtectedRoute allowedRoles={EMPLOYEE_ROLES}>
                  <EmployeeLayout />
                </ProtectedRoute>
              }
            >
              <Route index element={<Navigate to="/emp/profile" replace />} />
              <Route path="profile" element={<EmployeeProfilePage />} />
              <Route path="attendance" element={<EmployeeAttendancePage />} />
              <Route path="leaves" element={<EmployeeLeavesPage />} />
              <Route path="salary" element={<EmployeeSalaryPage />} />
              <Route path="projects" element={<EmployeeProjectPage />} />
              <Route path="requests" element={<MyRequestsPage />} />
              <Route path="notifications" element={<EmployeeNotificationsPage />} />
            </Route>

            <Route
              path="/tl"
              element={
                <ProtectedRoute allowedRoles={TEAM_LEAD_ROLES}>
                  <TeamLeadLayout />
                </ProtectedRoute>
              }
            >
              <Route index element={<Navigate to="/tl/dashboard" replace />} />
              <Route path="dashboard" element={<TlDashboardPage />} />
              <Route path="my-team" element={<TlMyTeamPage />} />
              <Route path="leave-requests" element={<TlLeaveRequestsPage />} />
              {/* Attendance reuses the HR check-in/out module — same table, same data */}
              <Route path="attendance" element={<AttendancePage />} />
              <Route path="timesheets" element={<TlTimesheetsPage />} />
              <Route path="project-board" element={<TlProjectBoardPage />} />
              <Route path="performance-reviews" element={<TlPerformanceReviewsPage />} />
              <Route path="announcements" element={<TlAnnouncementsPage />} />
              <Route path="notifications" element={<NotificationsPage />} />
            </Route>

            <Route
              path="/"
              element={
                <ProtectedRoute allowedRoles={ADMIN_ROLES}>
                  <AdminLayout />
                </ProtectedRoute>
              }
            >
              <Route index element={<Navigate to="/dashboard" replace />} />
              <Route path="dashboard" element={<DashboardPage />} />
              <Route path="employees" element={<EmployeesPage />} />
              <Route path="attendance" element={<AttendancePage />} />
              <Route path="leave-requests" element={<LeaveRequestsPage />} />
              <Route path="payroll" element={<PayrollPage />} />
              <Route path="departments" element={<DepartmentsPage />} />
              <Route path="recruitment" element={<RecruitmentPage />} />
              <Route path="policy-documents" element={<PolicyDocumentsPage />} />
              <Route path="reports" element={<ReportsPage />} />
              <Route path="employee-requests" element={<EmployeeRequestsPage />} />
              <Route path="notifications" element={<NotificationsPage />} />
            </Route>

            <Route path="*" element={<Navigate to="/login" replace />} />
          </Routes>
        </BrowserRouter>
      </AuthProvider>
    </ThemeProvider>
  )
}
