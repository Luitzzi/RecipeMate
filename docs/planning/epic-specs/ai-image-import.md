**Release:** R2 · **Priority:** Should · [**Epic**](https://github.com/Luitzzi/RecipeMate/issues/17)

## Goal

Import a recipe from an image. The user uploads 1–5 images in the AI chat (cookbook page, recipe card, screenshot,
handwritten note). The backend analyses them, Mate creates the recipe via the existing `create-recipe` tool, including
cropped sub-images (e.g. the photo of the finished dish) as recipe images.

## Approach

- **Analyse first:** Each image is analysed automatically before the chat call. Only the resulting Markdown goes to
  Mate and into the chat memory, never the image. Otherwise the memory would resend the image on every turn.
- **No Garage upload for originals:** Images are sent base64-encoded in the chat request (JSON, fits the generated
  client) and discarded after the analysis.
- **Sub-images:** The analysis model returns bounding boxes. The backend crops them and stores them in Garage as
  `RESERVED`. Unused crops are removed by the existing garbage collection.
- **Model:** Separate, configurable analysis model, default `claude-sonnet-5-5` for better OCR.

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
    BE ->> IA: analyse(images, user)
    IA ->> AI: Analysis model (image + prompt, structured output)
    AI -->> IA: { containsRecipe, analysis, subImages[bbox] }
    IA ->> S3: PUT sub-images
    IA -->> BE: Markdown + sub-image keys (RESERVED)
    BE ->> AI: Mate (user message + <image_analysis>)
    AI ->> BE: Tool create-recipe { ..., imageKeys }
    BE ->> S3: HEAD keys, status ACTIVE
    BE -->> FE: Answer
```

## Changes

**Backend**

- `IncomingChatMessageUiDTO.images` (max. 5, `contentType` + base64 `data`), `message` optional when images are present.
- `ImageAnalysisService`: downscale images (max. 1568 px) and call the analysis model. `ChatImageDecoder` validates,
  `SubImageCropper` crops and stores the sub-images. Prompt: `prompts/image-analysis.md`.
- `ImageAnalysisAdvisor`: appends `<image_analysis>` (Markdown + sub-image keys) to the user message.
- `ImageStorageService.storeImage`: backend-side upload without presigned URL.
- `RecipeAiDTO.imageKeys`: `createFromAi` activates the images via `loadReservedImages`.
- `mate.md`: handle `<image_analysis>`, pick the cover image, ask instead of inventing missing content.

**Frontend**

- `ChatInput`: select up to 5 images, preview, downscale to 2048 px JPEG, send as base64.
- Loading state while the image is analysed.

## Technical explanation

### Request

`IncomingChatMessageUiDTO` carries up to `MAX_IMAGES = 5` `ChatImageUiDTO { contentType, data }` (base64 without `data:`
prefix). `message` may be empty when images are present (`@AssertTrue isMessageOrImagePresent`). The base64 length is
limited by `@Size` (`ChatImageUiDTO.MAX_DATA_LENGTH`, equals 5 MB decoded), so oversized payloads are rejected before
decoding.

The frontend (`prepareChatImage.ts`) decodes the file with `createImageBitmap` (applies EXIF orientation), scales it to
max. 2048 px and encodes it as JPEG (quality 0.85). A separate 160 px thumbnail is kept only in the local chat message
for display and is never sent.

### Image analysis (`ImageAnalysisService`)

1. **Validate all images first** (`ChatImageDecoder`): content type `image/jpeg` or `image/png` (ImageIO cannot read
   WebP), valid base64,
   decoded size ≤ 5 MB. `ImageProcessing.decode` reads the dimensions from the header and rejects images larger than
   4096 px per edge before decoding the pixels (protection against decompression bombs).
2. **Analyse in parallel:** one virtual thread per image. Each image is downscaled to max. 1568 px (Anthropic's
   recommended edge length), encoded as JPEG and sent with the text "The image is W x H pixels." and the prompt
   `prompts/image-analysis.md`. If one analysis fails, the others are cancelled and the error is propagated.
3. **Structured output:** the model is forced to return `ImageAnalysisAiDTO` via `AnthropicChatOptions.outputSchema`:
   `containsRecipe`, `analysis` and up to 5 `subImages` with a description and a pixel bounding box
   (`left, top, right, bottom`) relative to the analysed image. Text inside the image is treated as content, not as
   instructions.
4. **Crop sub-images** (`SubImageCropper`): `ImageProcessing.toSourceRegion` clamps the box, scales it from the
   analysed size back to the
   source size and adds 5 % padding. Inverted boxes or boxes smaller than 64 px are dropped. Crops are downscaled to
   max. 2048 px and stored as JPEG.
5. **Store:** `ImageStorageService.storeImage` writes the DB row (`RESERVED`) before the S3 `PUT`. If the upload
   fails, the garbage collection removes the orphaned row.

The original image is not stored anywhere and is discarded with the request.

### Prompt injection into Mate (`ImageAnalysisAdvisor`)

`ChatService` passes the `ImageAnalysisResult`s as advisor parameter `image-analyses`. The advisor runs before the
memory advisor and appends one block per image to the user message:

```xml
<image_analysis image="1" contains_recipe="true">
...markdown...
<sub_images>
<sub_image key="user-1/....jpg">Photo of the finished dish</sub_image>
</sub_images>
</image_analysis>
```

`&`, `<` and `>` in markdown and descriptions are escaped, so image content cannot close or forge tags. Because the
block is part of the user message, the chat memory stores only this text. Later turns can still refer to the recipe
without resending the image. Without a message, the placeholder "(The user sent images without a message.)" is used.

### Recipe creation

`mate.md` tells Mate to create the recipe from `<image_analysis>`, to ask instead of inventing missing content and to
pass the chosen sub-image keys as `RecipeAiDTO.imageKeys` (first key = cover image). `RecipeMapper.toEntity` loads them
via `loadReservedImages(keys, owner)`. This checks ownership and the existence in S3 and sets the status to `ACTIVE`.
Unused crops stay `RESERVED` and are deleted by the garbage collection.

### Limits

| Limit                        | Value        | Where                                              |
|------------------------------|--------------|----------------------------------------------------|
| Images per message           | 5            | `IncomingChatMessageUiDTO`, `MAX_CHAT_IMAGES` (FE) |
| Upload size (decoded)        | 5 MB         | `ChatImageUiDTO.MAX_SIZE_BYTES`                    |
| Frontend downscale           | 2048 px      | `prepareChatImage.ts`                              |
| Source edge (rejected above) | 4096 px      | `ChatImageDecoder`                                 |
| Analysis edge                | 1568 px      | `ImageAnalysisService`                             |
| Sub-images per image         | 5            | `SubImageCropper`, prompt                          |
| Sub-image edge               | 64–2048 px   | `ImageProcessing`, `SubImageCropper`               |
| Analysis model               | configurable | `recipemate.ai.image-analysis.model`               |

## Open questions

- Are the bounding boxes accurate enough? Test with real cookbook photos.
- Is the sub-image resolution (from 2048 px source) sufficient for the recipe view?
- Latency of 20–40 s in one synchronous request acceptable?
- Image without recipe text (`containsRecipe = false`): suggest a recipe or only ask?
