import { Upload, type UploadProps } from "antd";
import { useRef, useState } from "react";
import { useTranslation } from "react-i18next";

import { useNotification } from "#/common/hooks/useNotification.tsx";
import { ALLOWED_IMAGE_TYPES } from "#/common/imageUploadUtils.ts";
import {
  MAX_CHAT_IMAGES,
  prepareChatImage,
  type PreparedChatImage,
} from "#/page/ai_chat/utils/prepareChatImage.ts";

export type SelectedChatImage = PreparedChatImage & { id: string };

/**
 * Images selected for the next chat message.
 * Returns a `beforeUpload` handler for an antd `Upload`: files are prepared locally, not uploaded.
 */
export const useChatImages = () => {
  const { t } = useTranslation("aiChat");
  const notify = useNotification();

  const [images, setImages] = useState<SelectedChatImage[]>([]);
  const [preparingCount, setPreparingCount] = useState(0);
  // Counts selected and preparing images synchronously, `beforeUpload` runs once per file.
  const imageCountRef = useRef(0);

  const addImage = async (file: File) => {
    if (!ALLOWED_IMAGE_TYPES.includes(file.type)) {
      notify.error({ title: t("images.typeNotAllowed") });
      return;
    }
    if (imageCountRef.current >= MAX_CHAT_IMAGES) {
      notify.error({ title: t("images.tooMany", { max: MAX_CHAT_IMAGES }) });
      return;
    }

    imageCountRef.current++;
    setPreparingCount((count) => count + 1);
    try {
      const prepared = await prepareChatImage(file);
      setImages((prev) => [...prev, { ...prepared, id: crypto.randomUUID() }]);
    } catch {
      imageCountRef.current--;
      notify.error({ title: t("images.preparationFailed") });
    } finally {
      setPreparingCount((count) => count - 1);
    }
  };

  const removeImage = (id: string) => {
    imageCountRef.current--;
    setImages((prev) => prev.filter((image) => image.id !== id));
  };

  const clearImages = () => {
    imageCountRef.current = 0;
    setImages([]);
  };

  const beforeUpload: UploadProps["beforeUpload"] = (file) => {
    void addImage(file);
    // The images are sent with the message, not uploaded on their own.
    return Upload.LIST_IGNORE;
  };

  return {
    images,
    isPreparing: preparingCount > 0,
    beforeUpload,
    removeImage,
    clearImages,
  };
};
