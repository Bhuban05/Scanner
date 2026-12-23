import {
  Binary, Bug, Crosshair, FileText, History, LayoutDashboard, Network, Radar, Server, Settings,
} from 'lucide-react'

// `phase` marks pages whose backend lands in a later development phase.
export const NAV_ITEMS = [
  { to: '/', label: 'Dashboard', icon: LayoutDashboard, end: true },
  { to: '/scans/new', label: 'New Scan', icon: Radar },
  { to: '/targets', label: 'Targets', icon: Crosshair, phase: 2 },
  { to: '/assets', label: 'Assets', icon: Server, phase: 3 },
  { to: '/topology', label: 'Network Topology', icon: Network, phase: 6 },
  { to: '/vulnerabilities', label: 'Vulnerabilities', icon: Bug, phase: 5 },
  { to: '/algorithms', label: 'Algorithm Analysis', icon: Binary, phase: 9 },
  { to: '/scans', label: 'Scan History', icon: History, end: true },
  { to: '/reports', label: 'Reports', icon: FileText, phase: 10 },
  { to: '/settings', label: 'Settings', icon: Settings },
]
