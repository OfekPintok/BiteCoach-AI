import { z } from 'zod';

export const normalizedEmailSchema = z.string().trim().toLowerCase().pipe(z.email('Invalid email format'));

// POST /auth/register
export const RegisterDtoSchema = z.object({
  email: normalizedEmailSchema,
  password: z.string().min(6, 'Password must be at least 6 characters long'),
  name: z.string().min(2, 'Name must be at least 2 characters').optional(),
});
export type RegisterDto = z.infer<typeof RegisterDtoSchema>;

// POST /auth/login
export const LoginDtoSchema = z.object({
  email: normalizedEmailSchema,
  password: z.string().min(1, 'Password is required'),
});
export type LoginDto = z.infer<typeof LoginDtoSchema>;

// POST /auth/google
export const GoogleAuthDtoSchema = z.object({
  idToken: z.string().min(1, 'Google ID token is required'),
});
export type GoogleAuthDto = z.infer<typeof GoogleAuthDtoSchema>;
