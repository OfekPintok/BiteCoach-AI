# BiteCoach SDK — AI Parse Endpoint Contract (v2)

## Endpoints
- `POST /sdk/v1/ai/parse` — standard JSON response
- `POST /sdk/v1/ai/parse-stream` — SSE stream (`Accept: text/event-stream`) where `data` frames concatenate into the JSON payload below

## Request Body
```json
{
  "raw_input_text": "I ate 2 apples and 1 cup of coffee"
}
```

## Response Body (`ParseMealResponse` v2)
```json
{
  "opening_text": "Got it! Crisp and delicious. Here is the nutritional breakdown for your afternoon snack:",
  "items": [
    {
      "name": "Honeycrisp Apple",
      "emoji": "🍎",
      "qty": "2 medium (~360g)",
      "grams": 360,
      "cal": 190,
      "pro": 0.8,
      "carb": 50.0,
      "fat": 0.4,
      "water": 0
    },
    {
      "name": "Fresh Drip Coffee",
      "emoji": "☕",
      "qty": "1 cup (240ml)",
      "grams": 240,
      "cal": 5,
      "pro": 0.3,
      "carb": 0.0,
      "fat": 0.0,
      "water": 240
    }
  ],
  "coach_tip": "Apples provide soluble fiber that helps keep your afternoon energy steady."
}
```

## SDK Validation Rules (`HallucinationException`)
1. `items` must be non-empty.
2. Each item must have non-blank `name` and `qty`, and `grams > 0`.
3. `cal`, `pro`, `carb`, `fat`, and `water` must be finite and $\ge 0$.
4. At least one of `cal`, `pro`, `carb`, `fat`, or `water` must be $> 0$.
5. Calorie physics check per item: $|(\text{pro}\times 4 + \text{carb}\times 4 + \text{fat}\times 9) - \text{cal}| \le \max(15.0, 0.20 \times (\text{pro}\times 4 + \text{carb}\times 4 + \text{fat}\times 9))$.
6. Blank `emoji` defaults to `"🍽️"`. `opening_text` and `coach_tip` are trimmed (empty string allowed).
7. Totals (`MacroNutrients`) are always computed by the SDK as the sum of validated `items` (rounded to 1 decimal place for `pro`, `carb`, and `fat`).
