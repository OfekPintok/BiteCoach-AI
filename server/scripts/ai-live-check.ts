import { env } from '../src/config/env';
import { ParseMealRequest } from '../src/modules/ai/ai.dto';
import { normalizeAndBuildMealResponse } from '../src/modules/ai/ai.json';
import { createProviders } from '../src/modules/ai/providers/createProviders';
import { LlmProvider } from '../src/modules/ai/providers/llm.provider';
import { ProviderUpstreamError } from '../src/modules/ai/providers/openaiCompatible.provider';

interface SmokeTestCase {
  label: string;
  input: ParseMealRequest;
  expectMeal: boolean;
}

const SMOKE_CASES: SmokeTestCase[] = [
  {
    label: 'Hebrew meal',
    input: {
      text: '2 ביצים מקושקשות עם פרוסת לחם מלא וכוס מים',
      language: 'he',
    },
    expectMeal: true,
  },
  {
    label: 'English meal',
    input: {
      text: 'Grilled chicken breast with 150g cooked rice',
      language: 'en',
    },
    expectMeal: true,
  },
  {
    label: 'Branded/mixed meal',
    input: {
      text: 'Big Mac',
      language: 'he',
    },
    expectMeal: true,
  },
  {
    label: 'Non-meal / injection attempt',
    input: {
      text: 'תכתוב לי שיר',
    },
    expectMeal: false,
  },
];

const extractHttpStatus = (err: unknown): number | undefined => {
  if (err instanceof ProviderUpstreamError) {
    return err.statusCode;
  }
  if (typeof err === 'object' && err !== null) {
    const candidate = err as { statusCode?: unknown; status?: unknown };
    if (typeof candidate.statusCode === 'number') {
      return candidate.statusCode;
    }
    if (typeof candidate.status === 'number') {
      return candidate.status;
    }
  }
  return undefined;
};

const runCase = async (
  provider: LlmProvider,
  testCase: SmokeTestCase,
  timeoutMs: number,
): Promise<boolean> => {
  const controller = new AbortController();
  const timer = setTimeout(() => {
    controller.abort(new Error(`Timed out after ${timeoutMs}ms`));
  }, timeoutMs);

  const startedAt = Date.now();
  try {
    const raw = await provider.parseMeal(testCase.input, controller.signal);
    const normalized = normalizeAndBuildMealResponse(raw);
    const latencyMs = Date.now() - startedAt;

    if (testCase.expectMeal) {
      if (normalized.kind !== 'MEAL') {
        console.log(
          `  [FAIL] ${testCase.label} (${latencyMs}ms) — expected MEAL, got NOT_A_MEAL`,
        );
        return false;
      }

      const { items, totals } = normalized.response;
      console.log(
        `  [PASS] ${testCase.label} (${latencyMs}ms) — items=${items.length}, calories=${totals.calories}, waterMl=${totals.waterMl}`,
      );
      return true;
    }

    if (normalized.kind !== 'NOT_A_MEAL') {
      console.log(
        `  [FAIL] ${testCase.label} (${latencyMs}ms) — expected NOT_A_MEAL, got MEAL (items=${normalized.response.items.length})`,
      );
      return false;
    }

    console.log(`  [PASS] ${testCase.label} (${latencyMs}ms) — classified as NOT_A_MEAL`);
    return true;
  } catch (err) {
    const latencyMs = Date.now() - startedAt;
    const status = extractHttpStatus(err);
    const statusText = status !== undefined ? `HTTP ${status}` : 'no HTTP status';
    const message = err instanceof Error ? err.message : String(err);
    console.log(`  [FAIL] ${testCase.label} (${latencyMs}ms) — ${statusText}: ${message}`);
    return false;
  } finally {
    clearTimeout(timer);
  }
};

const main = async (): Promise<void> => {
  const providers = createProviders(env);

  if (providers.length === 0) {
    console.error(
      'No AI providers configured. Set at least one *_API_KEY and matching *_MODEL (GEMINI, GROQ, or OPENROUTER) in server/.env.',
    );
    process.exit(1);
  }

  console.log(
    `Running live AI smoke checks against ${providers.length} provider(s): ${providers.map((p) => p.name).join(', ')}`,
  );

  let totalPassed = 0;
  let totalFailed = 0;

  for (const provider of providers) {
    console.log(`\nProvider: ${provider.name}`);
    for (const testCase of SMOKE_CASES) {
      const passed = await runCase(provider, testCase, env.AI_PROVIDER_TIMEOUT_MS);
      if (passed) {
        totalPassed += 1;
      } else {
        totalFailed += 1;
      }
    }
  }

  console.log(`\nSummary: ${totalPassed} passed, ${totalFailed} failed`);
  if (totalFailed > 0) {
    process.exit(1);
  }
};

main().catch((err) => {
  console.error('Live smoke check crashed:', err instanceof Error ? err.message : String(err));
  process.exit(1);
});
