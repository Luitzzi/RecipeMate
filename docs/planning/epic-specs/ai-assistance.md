**Release:** MVP · **Priority:** Must · [**Epic**](https://github.com/Luitzzi/RecipeMate/issues/12)

## Goal

Build an AI chatbot that feels powerful and not like a bolt-on. "Mate" lives in a chat sidebar next to the app, knows
which recipe the user is looking at, answers cooking questions and creates or adapts recipes in the app.

## Key decisions

- **Spring AI with tool calling:** Mate reads and creates recipes through tools that call the existing services, with
  the permissions of the current user.
- **Context via advisors:** the current view and image analyses are added to the user message by advisors
  ("middlewares"), not by the frontend.
- **No editing of existing recipes:** a change ("make it vegan") always creates a new recipe. The original stays
  untouched, so the AI can never overwrite user data.
- **Two-stage validation:** a JSON schema check and a separate validator agent check every AI-created recipe before it
  is saved. Findings go back to Mate, which fixes them and calls the tool again.
- **In-memory chats:** chat memory lives in the backend only for the session, the frontend keeps the history in session
  storage. Nothing is persisted.

## Flow

```mermaid
sequenceDiagram
    participant FE as Frontend
    participant BE as ChatUiController / ChatService
    participant ADV as Advisors
    participant AI as Anthropic (Mate)
    participant T as RecipeTools
    participant V as Validator agent
    FE ->> BE: POST /api/chat/ (first message only)
    BE -->> FE: chatId
    FE ->> BE: POST /api/chat/{chatId} { message, currentView, images }
    BE ->> ADV: current view, image analyses, chat memory
    ADV ->> AI: <current_view> + message (+ <image_analysis>) + history
    AI ->> T: create-recipe { recipe }
    T ->> T: JSON schema check
    T ->> V: recipe as JSON
    V -->> T: { findings[] }
    alt findings
        T -->> AI: error with findings, Mate fixes and retries
    else ok
        T -->> AI: recipe ID
    end
    AI -->> BE: answer with [title](/recipe/<id>)
    BE -->> FE: answer (Markdown)
```

## Components

| Component                               | Responsibility                                                                               |
|-----------------------------------------|----------------------------------------------------------------------------------------------|
| `ChatUiController`                      | Create a chat, answer a message, rate limit per user                                         |
| `ChatService`                           | Chat ownership, call Mate, check the finish reason                                           |
| `AiChatConfig`                          | Chat clients (Mate, validator, image analysis), advisors, tools, chat memory                 |
| `CurrentViewAdvisor`                    | Prefix each user message with `<current_view>` (e.g. "viewing a RECIPE with ID 42")          |
| `ImageAnalysisAdvisor`                  | Append the image analyses, see [Image Recipe Import](ai-image-import.md)                     |
| `MessageChatMemoryAdvisor`              | Store and inject the conversation history                                                    |
| `RecipeTools`                           | `get-recipe`, `create-recipe` (schema check, validator agent, save for the current user)     |
| `UnitTools`                             | `convertWeight` between weight units                                                         |
| `useAiChatCurrentView.ts`               | Route `handle` (`AI_CHAT_HANDLE`) maps the open route to the `CurrentViewUiDTO`              |
| `useChatSession.ts` / `useChatMessaging.ts` | Chat ID and history in session storage, create the chat lazily, send messages            |

Prompts: `prompts/mate.md` (Mate), `prompts/recipe-validator.md` (validator agent).

**Security:** tools always act as the current user, the `AccessGuard` applies as everywhere else. Mate is told to not
retry or guess on access errors. A chat can only be used by the user who created it.

## Constraints

| Constraint              | Value                  | Where                         |
|-------------------------|------------------------|-------------------------------|
| Rate limit per user     | 40 requests / 5 min    | `ChatUiController`            |
| Messages in chat memory | 200                    | `AiChatConfig`                |
| Chat expiry             | 30 min without access  | `ChatService` (memory cleared) |
| Images per message      | 5                      | `IncomingChatMessageUiDTO`    |

A message needs text or at least one image.

## Errors

| Status | Cause                                              |
|--------|----------------------------------------------------|
| 404    | Chat unknown or expired                            |
| 429    | User rate limit                                    |
| 502    | AI response unusable (e.g. unexpected finish reason) |
| 503    | AI service overloaded, try again later             |

## Planned extensions

- [Recipe search tool](https://github.com/Luitzzi/RecipeMate/issues/66): summaries only (ID, title, description), Mate
  loads details with `get-recipe`.
- [Folder tools](https://github.com/Luitzzi/RecipeMate/issues/67): list, get, add/remove recipes, see [Folders](folders.md).
- [Recipe scraping](https://github.com/Luitzzi/RecipeMate/issues/17): paste website content, converted to Markdown.

Each extension updates `prompts/mate.md`.

## Open questions

- Should Mate be able to create and delete folders, or only sort recipes into them?
- Chats are lost after 30 minutes or a backend restart. Persist them?
- Responses are synchronous. Stream them for long answers?
