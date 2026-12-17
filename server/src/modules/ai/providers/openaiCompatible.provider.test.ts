import { afterEach, describe, expect, it, vi } from 'vitest';
import {
  OpenAiCompatibleProvider,
  ProviderUpstreamError,
} from './openaiCompatible.provider';

describe('OpenAiCompatibleProvider', () => {
  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('strips trailing slashes on baseUrl, sends Bearer auth and json_object response_format, and returns content', async () => {
    const fetchMock = vi.fn().mockResolvedValue(
      new Response(
        JSON.stringify({
          choices: [{ message: { content: '{"isMeal": false}' } }],
        }),
        { status: 200, headers: { 'Content-Type': 'application/json' } },
      ),
    );
    vi.stubGlobal('fetch', fetchMock);

    const provider = new OpenAiCompatibleProvider({
      name: 'groq',
      apiKey: 'secret-groq-key',
      baseUrl: 'https://api.example.com/openai/v1///',
      model: 'test-model',
    });

    const controller = new AbortController();
    const content = await provider.parseMeal(
      { text: 'two eggs', language: 'en' },
      controller.signal,
    );

    expect(content).toBe('{"isMeal": false}');
    expect(fetchMock).toHaveBeenCalledTimes(1);

    const [url, init] = fetchMock.mock.calls[0] as [string, RequestInit];
    expect(url).toBe('https://api.example.com/openai/v1/chat/completions');
    expect(init.method).toBe('POST');
    expect(init.signal).toBe(controller.signal);
    expect(init.headers).toEqual({
      'Content-Type': 'application/json',
      Authorization: 'Bearer secret-groq-key',
    });

    const parsedBody = JSON.parse(init.body as string) as {
      model: string;
      messages: Array<{ role: string; content: string }>;
      response_format: { type: string };
    };
    expect(parsedBody.model).toBe('test-model');
    expect(parsedBody.response_format).toEqual({ type: 'json_object' });
    expect(parsedBody.messages).toHaveLength(2);
    expect(parsedBody.messages[0].role).toBe('system');
    expect(parsedBody.messages[1].role).toBe('user');
    expect(parsedBody.messages[1].content).toContain('two eggs');
  });

  it('forwards AbortSignal to fetch and rethrows abort cleanly', async () => {
    const fetchMock = vi.fn().mockImplementation((_url: string, init?: RequestInit) => {
      return new Promise((_resolve, reject) => {
        init?.signal?.addEventListener(
          'abort',
          () => {
            const err = new Error('The operation was aborted');
            err.name = 'AbortError';
            reject(err);
          },
          { once: true },
        );
      });
    });
    vi.stubGlobal('fetch', fetchMock);

    const provider = new OpenAiCompatibleProvider({
      name: 'groq',
      apiKey: 'secret-key',
      baseUrl: 'https://api.example.com/v1',
      model: 'test-model',
    });

    const controller = new AbortController();
    const promise = provider.parseMeal({ text: 'salad' }, controller.signal);
    controller.abort();

    await expect(promise).rejects.toMatchObject({ name: 'AbortError' });
  });

  it('handles 429 and 500 with plain-text/HTML non-JSON error bodies safely without leaking apiKey', async () => {
    const secretKey = 'super-secret-api-key-12345';
    const cases = [
      {
        status: 429,
        body: `Rate limit exceeded for key ${secretKey}. Please retry later.`,
        contentType: 'text/plain',
      },
      {
        status: 500,
        body: `<html><body><h1>502 Bad Gateway</h1><p>${secretKey}</p>${'x'.repeat(400)}</body></html>`,
        contentType: 'text/html',
      },
    ];

    for (const testCase of cases) {
      const fetchMock = vi.fn().mockResolvedValue(
        new Response(testCase.body, {
          status: testCase.status,
          headers: { 'Content-Type': testCase.contentType },
        }),
      );
      vi.stubGlobal('fetch', fetchMock);

      const provider = new OpenAiCompatibleProvider({
        name: 'openrouter',
        apiKey: secretKey,
        baseUrl: 'https://openrouter.example.com/v1',
        model: 'test-model',
      });

      try {
        await provider.parseMeal({ text: 'pasta' }, new AbortController().signal);
        expect.unreachable('Expected ProviderUpstreamError');
      } catch (err) {
        expect(err).toBeInstanceOf(ProviderUpstreamError);
        const upstreamErr = err as ProviderUpstreamError;
        expect(upstreamErr.provider).toBe('openrouter');
        expect(upstreamErr.statusCode).toBe(testCase.status);
        expect(upstreamErr.message).not.toContain(secretKey);
        expect(upstreamErr.message.length).toBeLessThan(300);
      }
    }
  });

  it('rejects missing, empty, whitespace-only, or null choices[0].message.content', async () => {
    const invalidPayloads = [
      {},
      { choices: [] },
      { choices: [{}] },
      { choices: [{ message: {} }] },
      { choices: [{ message: { content: null } }] },
      { choices: [{ message: { content: '' } }] },
      { choices: [{ message: { content: '   ' } }] },
    ];

    for (const payload of invalidPayloads) {
      const fetchMock = vi.fn().mockResolvedValue(
        new Response(JSON.stringify(payload), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        }),
      );
      vi.stubGlobal('fetch', fetchMock);

      const provider = new OpenAiCompatibleProvider({
        name: 'groq',
        apiKey: 'key',
        baseUrl: 'https://api.example.com/v1',
        model: 'test-model',
      });

      await expect(
        provider.parseMeal({ text: 'apple' }, new AbortController().signal),
      ).rejects.toThrow();
    }
  });
});
