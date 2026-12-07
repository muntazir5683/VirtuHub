import { Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import ProtectedRoute from './components/ProtectedRoute';
import Layout from './components/Layout';
import Login from './pages/Login';
import RegisterPm from './pages/RegisterPm';
import ForgotPassword from './pages/ForgotPassword';
import NotificationsPage from './pages/NotificationsPage';
import PmDashboard from './pages/pm/PmDashboard';
import DevelopersPage from './pages/pm/DevelopersPage';
import LeavesPage from './pages/pm/LeavesPage';
import ProjectsPage from './pages/pm/ProjectsPage';
import TasksPage from './pages/pm/TasksPage';
import ProgressPage from './pages/pm/ProgressPage';
import FlagsPage from './pages/pm/FlagsPage';
import ChatPage from './pages/pm/ChatPage';
import ReportsPage from './pages/pm/ReportsPage';
import LeaveQueriesPage from './pages/pm/LeaveQueriesPage';
import PmAttendancePage from './pages/pm/AttendancePage';
import DevDashboard from './pages/developer/DevDashboard';
import DevLeavesPage from './pages/developer/DevLeavesPage';
import DailyWorkPage from './pages/developer/DailyWorkPage';
import DevTasksPage from './pages/developer/DevTasksPage';
import DevFlagsPage from './pages/developer/DevFlagsPage';
import LeaveQueryBotPage from './pages/developer/LeaveQueryBotPage';
import DevAttendancePage from './pages/developer/AttendancePage';

const pmLinks = [
  { to: '/pm', label: 'Overview', end: true },
  { to: '/pm/developers', label: 'Developers' },
  { to: '/pm/projects', label: 'Projects' },
  { to: '/pm/tasks', label: 'Tasks' },
  { to: '/pm/progress', label: 'Progress' },
  { to: '/pm/attendance', label: 'Attendance' },
  { to: '/pm/flags', label: 'Flags' },
  { to: '/pm/chat', label: 'Team chat' },
  { to: '/pm/reports', label: 'Report bot' },
  { to: '/pm/leave-queries', label: 'Leave queries' },
  { to: '/pm/leaves', label: 'Leave requests' },
  { to: '/pm/notifications', label: 'Notifications' },
];

const devLinks = [
  { to: '/dev', label: 'Overview', end: true },
  { to: '/dev/tasks', label: 'My tasks' },
  { to: '/dev/attendance', label: 'Attendance' },
  { to: '/dev/daily-work', label: "Today's work" },
  { to: '/dev/flags', label: 'Flags' },
  { to: '/dev/chat', label: 'Team chat' },
  { to: '/dev/leave-bot', label: 'Leave query bot' },
  { to: '/dev/leaves', label: 'Apply for leave' },
  { to: '/dev/notifications', label: 'Notifications' },
];

function HomeRedirect() {
  const { user } = useAuth();
  if (!user) return <Navigate to="/login" replace />;
  return <Navigate to={user.role === 'PM' ? '/pm' : '/dev'} replace />;
}

export default function App() {
  return (
    <AuthProvider>
      <Routes>
        <Route path="/" element={<HomeRedirect />} />
        <Route path="/login" element={<Login />} />
        <Route path="/register-pm" element={<RegisterPm />} />
        <Route path="/forgot-password" element={<ForgotPassword />} />

        <Route
          path="/pm"
          element={(
            <ProtectedRoute role="PM">
              <Layout links={pmLinks} />
            </ProtectedRoute>
          )}
        >
          <Route index element={<PmDashboard />} />
          <Route path="developers" element={<DevelopersPage />} />
          <Route path="projects" element={<ProjectsPage />} />
          <Route path="tasks" element={<TasksPage />} />
          <Route path="progress" element={<ProgressPage />} />
          <Route path="attendance" element={<PmAttendancePage />} />
          <Route path="flags" element={<FlagsPage />} />
          <Route path="chat" element={<ChatPage />} />
          <Route path="reports" element={<ReportsPage />} />
          <Route path="leave-queries" element={<LeaveQueriesPage />} />
          <Route path="leaves" element={<LeavesPage />} />
          <Route path="notifications" element={<NotificationsPage />} />
        </Route>

        <Route
          path="/dev"
          element={(
            <ProtectedRoute role="DEVELOPER">
              <Layout links={devLinks} />
            </ProtectedRoute>
          )}
        >
          <Route index element={<DevDashboard />} />
          <Route path="tasks" element={<DevTasksPage />} />
          <Route path="attendance" element={<DevAttendancePage />} />
          <Route path="daily-work" element={<DailyWorkPage />} />
          <Route path="flags" element={<DevFlagsPage />} />
          <Route path="chat" element={<ChatPage />} />
          <Route path="leave-bot" element={<LeaveQueryBotPage />} />
          <Route path="leaves" element={<DevLeavesPage />} />
          <Route path="notifications" element={<NotificationsPage />} />
        </Route>

        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </AuthProvider>
  );
}