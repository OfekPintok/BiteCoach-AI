import request from 'supertest';
import { describe, expect, it } from 'vitest';
import { app } from '../../app';

describe('Health module HTTP integration', () => {
  it('GET /api/health returns 200 with status, uptime, and ISO timestamp', async () => {
    const res = await request(app).get('/api/health');

    expect(res.status).toBe(200);
    expect(res.body.status).toBe('ok');
    expect(typeof res.body.uptime).toBe('number');
    expect(res.body.uptime).toBeGreaterThanOrEqual(0);
    expect(typeof res.body.timestamp).toBe('string');
    expect(Number.isNaN(Date.parse(res.body.timestamp))).toBe(false);
  });
});
