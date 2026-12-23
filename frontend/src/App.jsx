import { Route, Routes } from 'react-router-dom'
import AppLayout from './components/layout/AppLayout'
import { GuestRoute, ProtectedRoute } from './components/ProtectedRoute'
import LoginPage from './pages/LoginPage'
import RegisterPage from './pages/RegisterPage'
import DashboardPage from './pages/DashboardPage'
import SettingsPage from './pages/SettingsPage'
import NewScanPage from './pages/NewScanPage'
import ScanHistoryPage from './pages/ScanHistoryPage'
import ScanDetailPage from './pages/ScanDetailPage'
import ComingSoonPage from './pages/ComingSoonPage'
import NotFoundPage from './pages/NotFoundPage'

const LATER = [
  { path: 'targets', title: 'Targets', phase: 2, description: 'Manage targets, their approved scope and authorisation status.' },
  { path: 'assets', title: 'Assets', phase: 3, description: 'Hosts, open ports and services discovered by scans.' },
  { path: 'topology', title: 'Network Topology', phase: 6, description: 'Interactive network graph with BFS and DFS traversal.' },
  { path: 'vulnerabilities', title: 'Vulnerabilities', phase: 5, description: 'Normalised findings from Nmap, OWASP ZAP and NVD.' },
  { path: 'algorithms', title: 'Algorithm Analysis', phase: 9, description: 'BFS, DFS, Max Heap, Weighted Risk Scoring and TF-IDF similarity, run by the Java backend.' },
  { path: 'scans', title: 'Scan History', phase: 3, description: 'Every scan with its status, duration and results.' },
  { path: 'reports', title: 'Reports', phase: 10, description: 'PDF reports generated from database records.' },
]

export default function App() {
  return (
    <Routes>
      <Route element={<GuestRoute />}>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
      </Route>
      <Route element={<ProtectedRoute />}>
        <Route element={<AppLayout />}>
          <Route index element={<DashboardPage />} />
          <Route path="settings" element={<SettingsPage />} />
          <Route path="scans/new" element={<NewScanPage />} />
          <Route path="scans" element={<ScanHistoryPage />} />
          <Route path="scans/:id" element={<ScanDetailPage />} />
          {LATER.map((p) => (
            <Route key={p.path} path={p.path} element={<ComingSoonPage {...p} />} />
          ))}
          <Route path="*" element={<NotFoundPage />} />
        </Route>
      </Route>
    </Routes>
  )
}
