import { Link } from 'react-router-dom'

export default function NotFoundPage() {
  return (
    <div className="flex min-h-[50vh] flex-col items-center justify-center text-center">
      <p className="text-5xl font-semibold text-accent">404</p>
      <p className="mt-2 text-sm text-muted">This page does not exist.</p>
      <Link to="/" className="mt-4 text-sm text-accent hover:underline">Back to dashboard</Link>
    </div>
  )
}
