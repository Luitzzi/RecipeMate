import type { ChatImageUiDTO } from "#/generated/interface-api.ts";

/** Images per message, must match `ChatRequestUiDTO.MAX_IMAGES` in the backend. */
export const MAX_CHAT_IMAGES = 5;

/** Longer edge of the image sent to the backend, keeps the request small. */
const MAX_EDGE = 2048;
/** Longer edge of the thumbnail shown in the chat history. */
const THUMBNAIL_EDGE = 160;
const CONTENT_TYPE = "image/jpeg";
const JPEG_QUALITY = 0.85;
/** JPEG has no transparency, transparent areas become white. */
const BACKGROUND = "white";

export type PreparedChatImage = {
  image: ChatImageUiDTO;
  /** Small JPEG data url, stored with the chat history. */
  thumbnail: string;
};

const toScaledDataUrl = (bitmap: ImageBitmap, maxEdge: number) => {
  const scale = Math.min(1, maxEdge / Math.max(bitmap.width, bitmap.height));
  const canvas = document.createElement("canvas");
  canvas.width = Math.max(1, Math.round(bitmap.width * scale));
  canvas.height = Math.max(1, Math.round(bitmap.height * scale));

  const context = canvas.getContext("2d");
  if (!context) throw new Error("Canvas 2D context is not available");
  context.fillStyle = BACKGROUND;
  context.fillRect(0, 0, canvas.width, canvas.height);
  context.drawImage(bitmap, 0, 0, canvas.width, canvas.height);
  return canvas.toDataURL(CONTENT_TYPE, JPEG_QUALITY);
};

/**
 * Downscales the image and encodes it as base64 JPEG for the chat request.
 * `createImageBitmap` applies the EXIF orientation, so photos are upright.
 */
export const prepareChatImage = async (
  file: File,
): Promise<PreparedChatImage> => {
  const bitmap = await createImageBitmap(file);
  try {
    const dataUrl = toScaledDataUrl(bitmap, MAX_EDGE);
    return {
      image: {
        contentType: CONTENT_TYPE,
        data: dataUrl.slice(dataUrl.indexOf(",") + 1),
      },
      thumbnail: toScaledDataUrl(bitmap, THUMBNAIL_EDGE),
    };
  } finally {
    bitmap.close();
  }
};
