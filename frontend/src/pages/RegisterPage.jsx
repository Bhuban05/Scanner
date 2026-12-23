import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { UserPlus } from 'lucide-react'
import AuthLayout from './AuthLayout'
import Input from '../components/ui/Input'
import Button from '../components/ui/Button'
import { useAuth } from '../context/AuthContext'
import { useToast } from '../components/ui/Toast'
import { apiErrorMessage } from '../lib/format'
import { passwordSchema } from '../lib/validation'

const schema = z
  .object({
    username: z.string().trim().min(3, 'At least 3 characters').max(50).regex(/^[A-Za-z0-9._-]+$/, 'Letters, digits, dot, underscore and hyphen only'),
    email: z.string().trim().email('Enter a valid email'),
    fullName: z.string().trim().max(120).optional(),
    password: passwordSchema,
    confirm: z.string(),
  })
  .refine((v) => v.password === v.confirm, { path: ['confirm'], message: 'Passwords do not match' })

export default function RegisterPage() {
  const { register: registerUser } = useAuth()
  const toast = useToast()
  const navigate = useNavigate()
  const [serverError, setServerError] = useState('')
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm({ resolver: zodResolver(schema) })

  const onSubmit = async ({ confirm, ...values }) => {
    setServerError('')
    try {
      await registerUser(values)
      toast.success('Account created')
      navigate('/', { replace: true })
    } catch (err) {
      setServerError(apiErrorMessage(err, 'Registration failed'))
    }
  }

  return (
    <AuthLayout
      title="Create an account"
      subtitle="The first account becomes the administrator. Later accounts are analysts."
      footer={<>Already registered? <Link to="/login" className="text-accent hover:underline">Sign in</Link></>}
    >
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        {serverError && <p className="rounded-lg border border-red-500/30 bg-red-500/10 px-3 py-2 text-sm text-red-300" role="alert">{serverError}</p>}
        <Input label="Username" autoComplete="username" autoFocus error={errors.username?.message} {...register('username')} />
        <Input label="Email" type="email" autoComplete="email" error={errors.email?.message} {...register('email')} />
        <Input label="Full name (optional)" autoComplete="name" error={errors.fullName?.message} {...register('fullName')} />
        <Input label="Password" type="password" autoComplete="new-password" hint="8+ characters with upper case, lower case and a digit" error={errors.password?.message} {...register('password')} />
        <Input label="Confirm password" type="password" autoComplete="new-password" error={errors.confirm?.message} {...register('confirm')} />
        <Button type="submit" icon={UserPlus} loading={isSubmitting} className="w-full">Create account</Button>
      </form>
    </AuthLayout>
  )
}
