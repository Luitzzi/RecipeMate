import { Button, Flex, Form, Input, Upload, type UploadProps } from "antd";
import type { TextAreaRef } from "antd/es/input/TextArea";
import { ImagePlus, SendHorizontal, X } from "lucide-react";
import {
  type KeyboardEvent,
  type Ref,
  useImperativeHandle,
  useRef,
  useState,
} from "react";
import { useTranslation } from "react-i18next";

import { useNotification } from "#/common/hooks/useNotification.tsx";
import { ALLOWED_IMAGE_TYPES } from "#/common/imageUploadUtils.ts";
import { ChatImageThumbnail } from "#/page/ai_chat/components/ChatImageThumbnail.tsx";
import {
  MAX_CHAT_IMAGES,
  prepareChatImage,
  type PreparedChatImage,
} from "#/page/ai_chat/utils/prepareChatImage.ts";
import { tokens } from "#/theme/tokens.ts";

type SelectedImage = PreparedChatImage & { id: string };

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
  const { t } = useTranslation("aiChat");
  const notify = useNotification();

  const [form] = Form.useForm<{ message?: string }>();
  const message = Form.useWatch("message", form) ?? "";

  const [images, setImages] = useState<SelectedImage[]>([]);
  const [preparingCount, setPreparingCount] = useState(0);
  // Counts selected and preparing images synchronously, `beforeUpload` runs once per file.
  const imageCountRef = useRef(0);

  const inputRef = useRef<TextAreaRef>(null);
  useImperativeHandle(ref, () => inputRef.current!, []);

  const canSend =
    !disabled &&
    preparingCount === 0 &&
    (message.trim().length > 0 || images.length > 0);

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

  const beforeUpload: UploadProps["beforeUpload"] = (file) => {
    void addImage(file);
    // The images are sent with the message, not uploaded on their own.
    return Upload.LIST_IGNORE;
  };

  const submit = () => {
    if (!canSend) return;

    sendMessage?.(
      message.trim(),
      images.map(({ image, thumbnail }) => ({ image, thumbnail })),
    );
    form.setFieldValue("message", "");
    setImages([]);
    imageCountRef.current = 0;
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
      {images.length > 0 && (
        <Flex wrap gap={tokens.gap.small}>
          {images.map(({ id, thumbnail }, index) => (
            <div key={id} style={{ position: "relative" }}>
              <ChatImageThumbnail
                src={thumbnail}
                alt={t("images.alt", { number: index + 1 })}
              />
              <Button
                size="small"
                shape="circle"
                aria-label={t("input.removeImage")}
                icon={<X size={tokens.iconSize.medium} />}
                onClick={() => removeImage(id)}
                style={{ position: "absolute", top: 0, right: 0 }}
              />
            </div>
          ))}
        </Flex>
      )}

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
            loading={preparingCount > 0}
            icon={<ImagePlus size={tokens.iconSize.medium} />}
          />
        </Upload>
        <Form form={form} onFinish={submit} style={{ flex: 1 }}>
          <Form.Item name="message" style={{ marginBottom: 0 }}>
            <Input.TextArea
              autoSize={{ minRows: 1, maxRows: 6 }}
              placeholder={placeholder ?? t("defaultPlaceholder")}
              onKeyDown={handleKeyDown}
              ref={inputRef}
            />
          </Form.Item>
        </Form>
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
