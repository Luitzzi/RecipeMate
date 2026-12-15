import { useState } from "react";
import { useTranslation } from "react-i18next";

import { useApi } from "#/api/apiContext.ts";
import { HttpError } from "#/api/HttpError.ts";
import { useMutation } from "#/common/hooks/useMutation.ts";
import { useNotification } from "#/common/hooks/useNotification.tsx";
import type {
  CurrentViewUiDTO,
  IncomingChatMessageUiDTO,
} from "#/generated/interface-api.ts";
import type { PreparedChatImage } from "#/page/ai_chat/utils/prepareChatImage.ts";

import { useChatSession } from "./useChatSession";

export const useChatMessaging = (currentView: CurrentViewUiDTO | undefined) => {
  const { t } = useTranslation("aiChat");
  const notify = useNotification();
  const api = useApi();

  const {
    chatId,
    setChatId,
    messages,
    addMessage,
    setLastMessageError,
    resetChat,
  } = useChatSession();

  // Number of images in the pending request, they are analysed before Mate answers.
  const [pendingImageCount, setPendingImageCount] = useState(0);

  const describeError = (error: Error) => {
    const status = error instanceof HttpError ? error.status : undefined;
    if (status === 429) return t("errors.rateLimited");
    if (status === 503) return t("errors.overloaded");
    return error.message;
  };

  const onMessageError = (error: Error) => {
    notify.error({
      title: t("answerFailed"),
      description: describeError(error),
    });
    setLastMessageError();
  };

  const startChat = async () => {
    const id = await api.chatApi.createChat();
    setChatId(id);
    return id;
  };

  const [requestAnswer, , loading] = useMutation(
    async (prompt: string, images: PreparedChatImage[]) => {
      const id = chatId ?? (await startChat());

      const request = {
        message: prompt || undefined,
        images: images.map(({ image }) => image),
        currentView: currentView!,
      } satisfies IncomingChatMessageUiDTO;
      return api.chatApi.answerMessage(id, request);
    },
  );

  const sendMessage = async (
    prompt: string,
    images: PreparedChatImage[] = [],
  ) => {
    const thumbnails = images.map(({ thumbnail }) => thumbnail);
    addMessage("user", prompt, thumbnails.length ? thumbnails : undefined);

    setPendingImageCount(images.length);
    const response = await requestAnswer(prompt, images)
      .catch(onMessageError)
      .finally(() => setPendingImageCount(0));
    if (response) addMessage("ai", response);
  };

  return { messages, sendMessage, loading, pendingImageCount, resetChat };
};
