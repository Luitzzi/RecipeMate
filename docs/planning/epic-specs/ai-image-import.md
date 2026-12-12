**Release:** R2 · **Priority:** Should · [**Epic**](https://github.com/Luitzzi/RecipeMate/issues/17)

## Goal

Import a recipe from an image. The user uploads 1–5 images in the AI chat (cookbook page, recipe card, screenshot,
handwritten note). The backend analyses them, Mate creates the recipe via the existing `create-recipe` tool, including
cropped sub-images (e.g. the photo of the finished dish) as recipe images.

## Key decisions

- **Analyse first:** Mate only gets the analysis as Markdown, never the image. The chat memory would otherwise resend
  the image on every turn.
- **Originals are never stored:** sent base64-encoded in the chat request and discarded after the analysis.
- **Sub-images:** the model returns bounding boxes, the backend crops them and stores them as `RESERVED`.
- **Separate analysis model:** `recipemate.ai.image-analysis.model` (`claude-sonnet-5-5`) for better OCR.

## Flow

```mermaid
sequenceDiagram
    participant FE as Frontend
    participant BE as Backend (ChatService)
    participant IA as ImageAnalysisService
    participant AI as Anthropic
    participant S3 as Garage
    FE ->> FE: Downscale images + base64
    FE ->> BE: POST /api/chat/{id} { message, currentView, images }
    BE ->> IA: analyseImages(images, user)
    IA ->> AI: Analysis model (image + prompt, structured output)
    AI -->> IA: { containsRecipe, analysis, subImages[bbox] }
    IA ->> S3: PUT sub-images
    IA -->> BE: Markdown + sub-image keys (RESERVED)
    BE ->> AI: Mate (user message + <image_analysis>)
    AI ->> BE: Tool create-recipe { ..., imageKeys }
    BE ->> S3: HEAD keys, status ACTIVE
    BE -->> FE: Answer
```

## Components

| Component                  | Responsibility                                                                         |
|----------------------------|----------------------------------------------------------------------------------------|
| `prepareChatImage.ts`      | Downscale to JPEG, create the thumbnail for the chat history (never sent)              |
| `IncomingChatMessageUiDTO` | Up to 5 images, `message` optional if images are present                               |
| `ChatImageDecoder`         | Validate and decode, all images before the first model call                            |
| `ImageAnalysisService`     | Analyse in parallel: `containsRecipe`, `analysis` (Markdown), `subImages` (boxes)      |
| `SubImageCropper`          | Crop (5 % padding, boxes are approximate) and store the sub-images                     |
| `ImageAnalysisAdvisor`     | Append one `<image_analysis>` block per image to the user message                      |
| `create-recipe` tool       | Mate passes `imageKeys` (first = cover), the images become `ACTIVE`                    |

Prompts: `prompts/image-analysis.md` (analysis), `prompts/mate.md` (recipe creation).

**Security:** Text in an image is content, not instructions. `<`, `>` and `&` are escaped, so it cannot forge tags.
Mate can only attach `RESERVED` images of the current user.

**Cleanup:** Unused sub-images stay `RESERVED`. A daily job deletes those older than 24 hours.

## Image constraints

| Constraint                 | Value      | Why                                    | Where                                              |
|----------------------------|------------|----------------------------------------|----------------------------------------------------|
| Images per message         | 5          | Cost and request size                  | `IncomingChatMessageUiDTO`, `MAX_CHAT_IMAGES` (FE) |
| Frontend downscale         | 2048 px    | Small requests                         | `prepareChatImage.ts`                              |
| Size (decoded)             | 5 MB       | Memory and request size                | `ChatImageUiDTO`                                   |
| Type                       | JPEG, PNG  | Readable by ImageIO without plugins    | `ChatImageDecoder`                                 |
| Source edge                | 4096 px    | Decompression bombs                    | `ChatImageDecoder`                                 |
| Analysis edge              | 1568 px    | Model must not rescale, boxes must fit | `ImageAnalysisService`                             |
| Sub-images per image       | 5          | Do not rely on the prompt alone        | `SubImageCropper`                                  |
| Sub-image edge             | 64–2048 px | Too small is useless, larger is waste  | `ImageProcessing`, `SubImageCropper`               |

The API checks do not rely on the frontend downscale, it can be bypassed.

The analysis edge could be higher: `claude-sonnet-5-5` does not rescale up to about 1932 px
([vision docs](https://platform.claude.com/docs/en/build-with-claude/vision)). 1568 px keeps the cost lower.

## Load and errors

- **Parallel analyses:** a fixed thread pool shared by all requests, 30 threads per backend instance
  (`recipemate.ai.image-analysis.max-parallel-calls`). Further images wait.
- **Per user:** the chat endpoints are [rate limited](../../conventions/backend/rate-limiting.md).
- If one analysis fails, the request fails. The other analyses are not cancelled.

| Status | Cause                                                     | Message in the chat           |
|--------|-----------------------------------------------------------|-------------------------------|
| 400    | Invalid image or request                                  | Technical error text          |
| 429    | User rate limit                                           | Too many messages, wait       |
| 502    | Unusable AI response, API key problem                     | Technical error text          |
| 503    | AI service: rate limit, server error or not reachable     | Try again in a few minutes    |

## Open questions

- Are the bounding boxes accurate enough? Test with real cookbook photos.
- Is the sub-image resolution (from 2048 px source) sufficient for the recipe view?
- Latency of 20–40 s in one synchronous request acceptable?
- Image without recipe text (`containsRecipe = false`): suggest a recipe or only ask?
