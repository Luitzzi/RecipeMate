import { Button, Flex, Input, Upload } from "antd";
import type { TextAreaRef } from "antd/es/input/TextArea";
import { ImagePlus, SendHorizontal } from "lucide-react";
import {
  type KeyboardEvent,
  type Ref,
  useImperativeHandle,
  useRef,
  useState,
} from "react";
import { useTranslation } from "react-i18next";

import { ALLOWED_IMAGE_TYPES } from "#/common/imageUploadUtils.ts";
import { useChatImages } from "#/page/ai_chat/hooks/useChatImages.ts";
import type { PreparedChatImage } from "#/page/ai_chat/utils/prepareChatImage.ts";
import { tokens } from "#/theme/tokens.ts";
import { ChatImagePreviews } from "##/src/page/ai_chat/components/image/ChatImagePreviews.tsx";

type Props = {
  sendMessage?: (message: string, images: PreparedChatImage[]) => void;
  placeholder?: string;
  disabled?: boolean;
  ref?: Ref<TextAreaRef>;
};

export const ChatInput = ({
  sendMessage,
  placeholder,
  disabled = false,
  ref,
}: Props) => {
  const { t } = useTranslation("aiChat");
  const { images, isPreparing, beforeUpload, removeImage, clearImages } =
    useChatImages();
  const [message, setMessage] = useState("");

  const inputRef = useRef<TextAreaRef>(null);
  useImperativeHandle(ref, () => inputRef.current!, []);

  const canSend =
    !disabled &&
    !isPreparing &&
    (message.trim().length > 0 || images.length > 0);

  const submit = () => {
    if (!canSend) return;

    sendMessage?.(message.trim(), images);
    setMessage("");
    clearImages();
    inputRef.current?.focus({ cursor: "end" });
  };

  const handleKeyDown = (e: KeyboardEvent<HTMLTextAreaElement>) => {
    // Send message on Enter (except on Shift+Enter)
    if (e.key === "Enter" && !e.shiftKey) {
      e.preventDefault();
      submit();
    }
  };

  return (
    <Flex vertical gap={tokens.gap.small}>
      <ChatImagePreviews images={images} onRemove={removeImage} />

      <Flex gap={tokens.gap.small}>
        <Upload
          accept={ALLOWED_IMAGE_TYPES.join(",")}
          multiple
          showUploadList={false}
          beforeUpload={beforeUpload}
          disabled={disabled}
        >
          <Button
            shape="square"
            aria-label={t("input.addImages")}
            title={t("input.addImages")}
            disabled={disabled}
            loading={isPreparing}
            icon={<ImagePlus size={tokens.iconSize.medium} />}
          />
        </Upload>
        <Input.TextArea
          value={message}
          onChange={(e) => setMessage(e.target.value)}
          autoSize={{ minRows: 1, maxRows: 6 }}
          placeholder={placeholder ?? t("input.defaultPlaceholder")}
          onKeyDown={handleKeyDown}
          ref={inputRef}
          style={{ flex: 1, overscrollBehavior: "contain" }}
        />
        <Button
          type="primary"
          shape="square"
          disabled={!canSend}
          onClick={submit}
          icon={<SendHorizontal size={tokens.iconSize.medium} />}
        />
      </Flex>
    </Flex>
  );
};
