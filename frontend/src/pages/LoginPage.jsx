import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { LogIn } from 'lucide-react'
import AuthLayout from './AuthLayout'
import Input from '../components/ui/Input'
import Button from '../components/ui/Button'
import { useAuth } from '../context/AuthContext'
import { apiErrorMessage } from '../lib/format'

const schema = z.object({
  username: z.string().trim().min(1, 'Username is required'),
  password: z.string().min(1, 'Password is required'),
})

export default function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [serverError, setServerError] = useState('')
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm({ resolver: zodResolver(schema) })

  const onSubmit = async (values) => {
    setServerError('')
    try {
      await login(values)
      navigate(location.state?.from || '/', { replace: true })
    } catch (err) {
      setServerError(apiErrorMessage(err, 'Login failed'))
    }
  }

  return (
    <AuthLayout
      title="Algorithm-Based Network and Vulnerability Scanner"
      subtitle="Sign in to continue"
      footer={<>No account? <Link to="/register" className="text-accent hover:underline">Create one</Link></>}
    >
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        {serverError && <p className="rounded-lg border border-red-500/30 bg-red-500/10 px-3 py-2 text-sm text-red-300" role="alert">{serverError}</p>}
        <Input label="Username" autoComplete="username" autoFocus error={errors.username?.message} {...register('username')} />
        <Input label="Password" type="password" autoComplete="current-password" error={errors.password?.message} {...register('password')} />
        <Button type="submit" icon={LogIn} loading={isSubmitting} className="w-full">Sign in</Button>
      </form>
    </AuthLayout>
  )
}
