# **🥗 BiteCoach AI**

**Product Requirements & Technical Specification Document**

## **1\. Product Vision (Overview)**

A smart, AI-driven nutrition tracking application. Unlike traditional calorie calculators that require tedious manual searching for ingredients, **BiteCoach** allows for natural language data entry.

The system acts as a proactive agent (**Proactive Coach**) that learns user habits, alerts about nutritional gaps in real-time, and predicts future actions to minimize the friction of daily logging.

## **2\. Core User Experience (Core Flow)**

* **Authentication:** Simple, low-friction login based on email and password.  
* **Daily Dashboard (The Feed):** The main screen displays a feed of the meals logged today, sorted chronologically. The view resets every midnight, but the history is safely retained on the server for tracking and insights.  
* **Metrics (HUD):** Located at the top of the screen (under the toolbar), providing a daily snapshot. This includes visual meters for tracking calories, protein, carbohydrates, fat, and water against the user's static baseline goals.  
* **Input & Logging:** A free-text input field.  
  * *Example:* "3 tablespoons of rice, 200 grams of chicken breast, and half a liter of water."  
  * *Flow:* The input is sent to the backend, decoded by an AI model, and returned to the UI as a detailed meal card with a full macronutrient breakdown.

## **3\. MVP Features**

### **🧠 NLP Logging (Natural Entry)**

The core engine that parses free text and converts it into accurate nutritional metrics, removing the need for manual ingredient searching.

### **🤖 The Proactive Coach**

* **Smart Alerts:** Identifies critical deficits (e.g., a significant lag in the daily protein or water goal approaching the evening) and notifies the user.  
* **Skipped Meal Detection:** The system learns regular meal windows and triggers an alert if 2-3 hours have passed beyond the expected time without a logged meal.

### **⚡ Predictive Quick-Add**

Instead of relying on manual template creation, the system offers context- and time-aware quick-add cards.

* *Example:* If the system identifies a consistent pattern of drinking instant coffee every morning at 08:00, the UI will surface a dedicated button to log it with a single tap when the app is opened at that time.

### **✏️ Manual Override**

A fallback mechanism allowing the user to tap into an AI-generated meal card and manually edit the numerical values. This ensures users retain control and can correct any deviations or model inaccuracies.

## **4\. Backlog / Future Scope (Post-MVP)**

* **🎙️ Voice-to-Text:** Adding a voice recording interface for completely frictionless logging without typing (deferred to prioritize a rapid base release).  
* **⚖️ Dynamic Macros:** Adjusting target nutritional goals on the fly based on context (e.g., higher carb/protein targets for heavy training days versus rest days).

## **5\. High-Level Data Entities**

| Entity | Attributes / Schema | Description |
| :---- | :---- | :---- |
| **Users** | ID, email, baseline\_macro\_goals, timezone\_settings | Core user profile and goal settings. |
| **Meals** | Meal ID, User ID, timestamp, raw\_input\_text, calculated\_macros *(cal/pro/carb/fat/water)*, source\_status *(AI / Manual)* | Individual log entries generated via text or quick-add. Single Source of Truth for nutrition logs. |
| **CoachInsights** | Event ID, User ID, alert\_type, timestamp | An event log table to track proactive alerts dispatched to the user, ensuring duplicate notifications are not sent for the same missed meal. |

## **6\. System Design & Technical Architecture**

### **6.1 Executive Summary & Core Flows**

The BiteCoach architecture is designed for a seamless, intelligent user experience, heavily relying on an efficient backend and robust external AI services. The primary flow involves the mobile client communicating with a containerized Node.js backend. User text inputs are processed, parsed via an LLM to extract nutritional data, and stored securely. Concurrently, a background process (Proactive Coach) analyzes habits and streams real-time alerts back to the client.

### **6.2 High-Level Architecture & End-to-End Flow**

**Request Lifecycle (e.g., Logging a Meal):**

1. **Client:** User inputs "1 apple and 2 eggs" into the React Native app.  
2. **Network/Edge:** The app sends an HTTPS REST request to the PaaS API Gateway, where the JWT Auth Middleware validates the user's identity (via HttpOnly cookies) and the global rate limiter (Redis) checks quotas.  
3. **API Service:** The request reaches the Core API (Meal Logging Service).  
4. **LLM Adapter:** The text is passed to the AI Integration Layer.  
   * *Step 1:* Check Redis In-Memory Cache for identical recent queries to bypass API calls.  
   * *Step 2 (Cache Miss):* Forward request to the primary LLM (Gemini API).  
   * *Step 3 (Fallback):* If Gemini returns an HTTP 429, the Circuit Breaker trips and routes the request to the fallback LLM (OpenAI API).  
5. **Database:** The parsed macros are returned to the API service, which records the new meal in the PostgreSQL Meals table and updates Redis cache.  
6. **Response:** The API returns the parsed meal card data to the client.  
7. **Real-Time Push:** In parallel, if the new log triggers an insight (or clears a pending alert), the Proactive Coach Engine pushes an update to the client via Server-Sent Events (SSE).

### **6.3 Tech Stack & Infrastructure**

* **Backend:** Node.js, Express (Feature-first modular architecture), TypeScript.  
* **Mobile Client:** React Native, Zustand (Global state).  
* **DevOps:** Docker containerization. Deployed on container-aware PaaS (e.g., Fly.io, Cloud Run) for MVP, with a growth path to Kubernetes (K8s).  
* **Real-time Protocol:** Server-Sent Events (SSE) for unidirectional server-to-client push (efficient, no WebSockets needed).

### **6.4 Database & State Management**

* **Primary DB:** PostgreSQL. Manages structured relational data.  
* **Single Source of Truth (SSOT):** To avoid data anomalies when users edit or delete meals via Manual Override, daily aggregations (DailyLogs) are **NOT** stored as a physical table. Instead, DailyLogs is implemented as a **PostgreSQL View** (or dynamically aggregated query at runtime) computed directly from the Meals table.  
* **Caching & State:** Redis. Utilized strictly for rate-limiting (API Gateway) and caching frequent LLM responses (AI Layer).

**Key DB Schemas & Views:**

| Entity Type | Name | Primary Key | Foreign Keys | Key Columns / Definition |
| :---- | :---- | :---- | :---- | :---- |
| **Table** | Users | id (UUID) | None | email, password\_hash, baseline\_macros (JSONB), timezone |
| **Table** | Meals | id (UUID) | user\_id \-\> Users | timestamp, raw\_text, calories, protein, carbs, fat, water, status (ENUM: AI/Manual) |
| **View** | DailyLogs | N/A | user\_id \-\> Users | Computed aggregation: date, SUM(calories), SUM(protein), SUM(carbs), SUM(fat), SUM(water) per user per date. |
| **Table** | CoachInsights | id (UUID) | user\_id \-\> Users | alert\_type (ENUM), timestamp, resolved (Boolean) |

### **6.5 Authentication & Security**

* **Strategy:** Stateless JWT.  
* **Storage:** Tokens are stored exclusively in secure HttpOnly, SameSite=Strict cookies. This prevents client-side JavaScript (XSS attacks) from reading or tampering with the authentication token.  
* **Session Lifecycle:** Because client JS cannot access or delete HttpOnly cookies directly, explicit logout is handled via a dedicated server endpoint (POST /auth/logout) that responds with an expired Set-Cookie header to wipe the cookie from the client device.

### **6.6 External Integrations (The AI Layer)**

* **Strategy:** Dual-LLM fallback (Circuit Breaker / Adapter Pattern).  
* **Primary Engine:** Google Gemini API (Free Tier).  
* **Fallback Engine:** OpenAI API.  
* **Scope:** MVP is strictly text-based input.

### **6.7 API Design (Key Endpoints)**

| Endpoint | Method | Description |
| :---- | :---- | :---- |
| /auth/login | POST | Authenticates user credentials and sets HttpOnly JWT cookie. |
| /auth/logout | POST | Clears authentication by setting the HttpOnly cookie expiration date to the past. |
| /meals | POST | Submits natural language text, returns parsed meal object. |
| /meals/today | GET | Retrieves daily feed and aggregated metrics from the DailyLogs view. |
| /meals/:id | PATCH | Manual override for an AI-generated meal. |
| /coach/stream | GET (SSE) | Establishes the Server-Sent Events connection for real-time proactive alerts. |

### **6.8 Future Scalability**

* **Image Processing:** Expanding the AI layer to accept image uploads for computer-vision based meal logging.  
* **Kubernetes (K8s):** Migrating the Dockerized backend from a simple PaaS to a managed K8s cluster (e.g., GKE, EKS) for better orchestration and auto-scaling as user load increases.  
* **Web Client:** Building a React-based web dashboard (post-MVP) that consumes the same API layer.
