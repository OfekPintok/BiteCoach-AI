# BiteCoach AI — Agent Engineering & Reporting Rules

## Mandatory Reporting Rule
Whenever proposing a design or summarizing completed code, you MUST start your message with a **`### TL;DR (Bottom Line)`** block containing:
1. **What Changed (Plain English):** 2–3 sentences explaining the functional change with ZERO class names.
2. **Data Flow Diagram:** A single-line or compact ASCII flow showing how the components talk to each other (e.g., `Chip Tap -> MealLogger -> FeedViewModel -> MealRepository`).
3. **New/Modified Contracts Dictionary:** A compact table of ONLY the public interfaces/models touched, with a 1-sentence role description for each.

Never dump a wall of class names without this header.
