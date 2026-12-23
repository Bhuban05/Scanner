import { Construction } from 'lucide-react'
import PageHeader from '../components/ui/PageHeader'
import Card from '../components/ui/Card'
import { EmptyState } from '../components/ui/States'

/** Placeholder for pages whose backend is built in a later phase. Shows no sample data. */
export default function ComingSoonPage({ title, phase, description }) {
  return (
    <>
      <PageHeader title={title} description={description} />
      <Card>
        <EmptyState
          icon={Construction}
          title={`Planned for Phase ${phase}`}
          message="This page is wired into navigation now. It will show real scanner data once its backend is implemented. No placeholder results are displayed."
        />
      </Card>
    </>
  )
}
