# Android AI Pantry Agent — Jetpack Compose • Clean Architecture • Multi-LLM

Production-structured Android application demonstrating **Applied Mobile AI Engineering** with runtime multi-provider switching (**Google Gemini** & **Anthropic Claude**), **Multimodal Vision**, **2-Way Tool Calling**, and **Human-in-the-Loop (HITL) Safety Guardrails**.

## Architecture & Engineering Highlights

- **Multi-Provider Strategy Pattern (`AgentService`):** Pure Kotlin domain interface decoupling the `ViewModel` from LLM vendors, supporting runtime switching between **Firebase AI (Gemini)** and **Anthropic Claude Messages API (Ktor Client)**.
- **2-Way Agentic Tool Calling:** Implements `FunctionDeclaration` and `FunctionResponsePart` (`Chat` loop) so agents can both mutate Room storage (`addItemToList`) and inspect live pantry state (`getShoppingList`) before reasoning.
- **Human-in-the-Loop (HITL) Safety Guardrails:** Destructive actions (`clearShoppingList`) and multimodal vision extractions require explicit user confirmation via Material 3 dialogs/cards before modifying SQLite state.
- **Multimodal Vision Scanner:** High-resolution camera capture (`FileProvider` + `TakePicture`) and `PickVisualMedia` gallery integration to extract grocery items from photos or receipts.
- **Schema-Enforced Structured JSON Output:** Deterministic JSON generation mapped directly to `@Serializable` Kotlin models (`RecipeSuggestion`) rendered as Material 3 cards.
- **Modern Android Stack:** Clean Architecture (`domain` / `data` / `ui`), **Hilt DI**, **Room Database** with reactive `Flow`, **Kotlin Coroutines**, and automated **GitHub Actions CI** running JVM unit tests.

## Setup
1. Clone the repository.
2. Add your Firebase `google-services.json` inside `app/` (with **Firebase AI Logic** and **App Check** enabled).
3. *(Optional)* Add `CLAUDE_API_KEY=your_key` to `local.properties` to enable Anthropic Claude.
4. Run `./gradlew testDebugUnitTest` or launch on an Android device/emulator.


https://github.com/user-attachments/assets/33863159-7c0a-4781-a165-a84533b8d9bb


