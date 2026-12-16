import { describe, expect, it } from 'vitest';
import {
  GoogleAuthDtoSchema,
  LoginDtoSchema,
  RegisterDtoSchema,
  normalizedEmailSchema,
} from './auth.dto';

describe('Auth DTO schemas', () => {
  describe('normalizedEmailSchema', () => {
    it('trims whitespace and lowercases valid emails', () => {
      const parsed = normalizedEmailSchema.parse('  Alice.Smith@Example.COM  ');
      expect(parsed).toBe('alice.smith@example.com');
    });

    it('rejects invalid email formats', () => {
      for (const bad of ['', '   ', 'not-an-email', 'missing@', '@domain.com', 'a b@c.com']) {
        expect(normalizedEmailSchema.safeParse(bad).success).toBe(false);
      }
    });
  });

  describe('RegisterDtoSchema', () => {
    it('accepts valid registration payload with optional name', () => {
      const withName = RegisterDtoSchema.parse({
        email: '  USER@Example.com ',
        password: '123456',
        name: 'Al',
      });
      expect(withName).toEqual({
        email: 'user@example.com',
        password: '123456',
        name: 'Al',
      });

      const withoutName = RegisterDtoSchema.parse({
        email: 'user@example.com',
        password: 'password123',
      });
      expect(withoutName).toEqual({
        email: 'user@example.com',
        password: 'password123',
      });
    });

    it('rejects password shorter than 6 characters', () => {
      const result = RegisterDtoSchema.safeParse({
        email: 'user@example.com',
        password: '12345',
      });
      expect(result.success).toBe(false);
    });

    it('rejects name shorter than 2 characters when provided', () => {
      const result = RegisterDtoSchema.safeParse({
        email: 'user@example.com',
        password: 'password123',
        name: 'A',
      });
      expect(result.success).toBe(false);
    });
  });

  describe('LoginDtoSchema', () => {
    it('normalizes email and accepts any non-empty password', () => {
      const parsed = LoginDtoSchema.parse({
        email: '  Bob@Test.IO ',
        password: 'x',
      });
      expect(parsed).toEqual({ email: 'bob@test.io', password: 'x' });
    });

    it('rejects empty password or invalid email', () => {
      expect(LoginDtoSchema.safeParse({ email: 'bob@test.io', password: '' }).success).toBe(false);
      expect(LoginDtoSchema.safeParse({ email: 'invalid', password: 'secret' }).success).toBe(false);
    });
  });

  describe('GoogleAuthDtoSchema', () => {
    it('accepts a non-empty idToken and rejects empty or missing values', () => {
      expect(GoogleAuthDtoSchema.parse({ idToken: 'tok-123' })).toEqual({ idToken: 'tok-123' });
      expect(GoogleAuthDtoSchema.safeParse({ idToken: '' }).success).toBe(false);
      expect(GoogleAuthDtoSchema.safeParse({}).success).toBe(false);
    });
  });
});
