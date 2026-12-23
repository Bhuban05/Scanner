import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { KeyRound, Save, Users } from 'lucide-react'
import PageHeader from '../components/ui/PageHeader'
import Card from '../components/ui/Card'
import Input from '../components/ui/Input'
import Button from '../components/ui/Button'
import ConfirmDialog from '../components/ui/ConfirmDialog'
import { Badge } from '../components/ui/Badge'
import { EmptyState, ErrorState, Spinner } from '../components/ui/States'
import { useToast } from '../components/ui/Toast'
import { useAuth } from '../context/AuthContext'
import { userApi } from '../api/auth'
import { useAsync } from '../lib/useAsync'
import { apiErrorMessage, formatDate, titleCase } from '../lib/format'
import { passwordSchema } from '../lib/validation'

const profileSchema = z.object({
  email: z.string().trim().email('Enter a valid email'),
  fullName: z.string().trim().max(120).optional(),
})

const passwordFormSchema = z
  .object({ currentPassword: z.string().min(1, 'Required'), newPassword: passwordSchema, confirm: z.string() })
  .refine((v) => v.newPassword === v.confirm, { path: ['confirm'], message: 'Passwords do not match' })

export default function SettingsPage() {
  const { isAdmin } = useAuth()
  return (
    <>
      <PageHeader title="Settings" description="Your profile, password and (for administrators) user accounts." />
      <div className="grid gap-6 lg:grid-cols-2">
        <ProfileCard />
        <PasswordCard />
      </div>
      {isAdmin && <UsersCard />}
    </>
  )
}

function ProfileCard() {
  const { user, setUser } = useAuth()
  const toast = useToast()
  const { register, handleSubmit, formState: { errors, isSubmitting, isDirty }, reset } = useForm({
    resolver: zodResolver(profileSchema),
    defaultValues: { email: user.email, fullName: user.fullName || '' },
  })

  const onSubmit = async (values) => {
    try {
      const updated = await userApi.updateMe(values)
      setUser(updated)
      reset({ email: updated.email, fullName: updated.fullName || '' })
      toast.success('Profile updated')
    } catch (err) {
      toast.error(apiErrorMessage(err, 'Could not update profile'))
    }
  }

  return (
    <Card title="Profile" subtitle={`Signed in as ${user.username} · ${titleCase(user.role)}`}>
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        <Input label="Username" value={user.username} disabled readOnly />
        <Input label="Email" type="email" error={errors.email?.message} {...register('email')} />
        <Input label="Full name" error={errors.fullName?.message} {...register('fullName')} />
        <div className="flex items-center justify-between">
          <p className="text-xs text-muted">Member since {formatDate(user.createdAt, false)}</p>
          <Button type="submit" icon={Save} loading={isSubmitting} disabled={!isDirty}>Save</Button>
        </div>
      </form>
    </Card>
  )
}

function PasswordCard() {
  const toast = useToast()
  const { register, handleSubmit, formState: { errors, isSubmitting }, reset } = useForm({ resolver: zodResolver(passwordFormSchema) })

  const onSubmit = async ({ currentPassword, newPassword }) => {
    try {
      await userApi.changePassword({ currentPassword, newPassword })
      reset({ currentPassword: '', newPassword: '', confirm: '' })
      toast.success('Password changed. Other sessions have been signed out.')
    } catch (err) {
      toast.error(apiErrorMessage(err, 'Could not change password'))
    }
  }

  return (
    <Card title="Change password" subtitle="Changing it signs out every other session.">
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        <Input label="Current password" type="password" autoComplete="current-password" error={errors.currentPassword?.message} {...register('currentPassword')} />
        <Input label="New password" type="password" autoComplete="new-password" hint="8+ characters with upper case, lower case and a digit" error={errors.newPassword?.message} {...register('newPassword')} />
        <Input label="Confirm new password" type="password" autoComplete="new-password" error={errors.confirm?.message} {...register('confirm')} />
        <div className="flex justify-end">
          <Button type="submit" icon={KeyRound} loading={isSubmitting}>Change password</Button>
        </div>
      </form>
    </Card>
  )
}

function UsersCard() {
  const { user: me } = useAuth()
  const toast = useToast()
  const users = useAsync(() => userApi.list())
  const [pending, setPending] = useState(null) // { user, change, label }
  const [saving, setSaving] = useState(false)

  const apply = async () => {
    setSaving(true)
    try {
      await userApi.update(pending.user.id, pending.change)
      toast.success(`${pending.user.username} updated`)
      users.reload()
    } catch (err) {
      toast.error(apiErrorMessage(err, 'Update failed'))
    } finally {
      setSaving(false)
      setPending(null)
    }
  }

  return (
    <Card className="mt-6" title="User accounts" subtitle="Administrators only" bodyClassName="p-0" action={<Users className="h-4 w-4 text-muted" />}>
      {users.loading ? (
        <Spinner />
      ) : users.error ? (
        <ErrorState message={apiErrorMessage(users.error)} onRetry={users.reload} />
      ) : !users.data.content.length ? (
        <EmptyState title="No users" />
      ) : (
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="text-xs uppercase tracking-wide text-muted">
              <tr className="border-b border-line">
                <th className="px-5 py-2.5 font-medium">User</th>
                <th className="px-3 py-2.5 font-medium">Role</th>
                <th className="px-3 py-2.5 font-medium">Status</th>
                <th className="px-3 py-2.5 font-medium">Last login</th>
                <th className="px-5 py-2.5 text-right font-medium">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-line">
              {users.data.content.map((u) => {
                const self = u.id === me.id
                const nextRole = u.role === 'ADMIN' ? 'ANALYST' : 'ADMIN'
                return (
                  <tr key={u.id}>
                    <td className="px-5 py-3">
                      <p className="text-slate-100">{u.fullName || u.username}{self && <span className="ml-2 text-xs text-muted">(you)</span>}</p>
                      <p className="text-xs text-muted">{u.username} · {u.email}</p>
                    </td>
                    <td className="px-3 py-3"><Badge tone={u.role === 'ADMIN' ? 'accent' : 'neutral'}>{titleCase(u.role)}</Badge></td>
                    <td className="px-3 py-3"><Badge tone={u.enabled ? 'success' : 'danger'}>{u.enabled ? 'Active' : 'Disabled'}</Badge></td>
                    <td className="px-3 py-3 text-xs text-muted">{formatDate(u.lastLoginAt)}</td>
                    <td className="px-5 py-3 text-right">
                      {!self && (
                        <div className="flex justify-end gap-1">
                          <Button variant="ghost" className="px-2 py-1 text-xs"
                            onClick={() => setPending({ user: u, change: { role: nextRole }, label: `Make ${u.username} ${titleCase(nextRole)}?` })}>
                            Make {titleCase(nextRole)}
                          </Button>
                          <Button variant="ghost" className="px-2 py-1 text-xs"
                            onClick={() => setPending({ user: u, change: { enabled: !u.enabled }, label: `${u.enabled ? 'Disable' : 'Enable'} ${u.username}?`, danger: u.enabled })}>
                            {u.enabled ? 'Disable' : 'Enable'}
                          </Button>
                        </div>
                      )}
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        </div>
      )}
      <ConfirmDialog
        open={!!pending}
        title={pending?.label}
        message={pending?.change.enabled === false ? 'The account is signed out immediately and cannot log in until re-enabled.' : 'This changes what the account is allowed to do.'}
        danger={pending?.danger}
        confirmLabel="Confirm"
        loading={saving}
        onConfirm={apply}
        onCancel={() => setPending(null)}
      />
    </Card>
  )
}
