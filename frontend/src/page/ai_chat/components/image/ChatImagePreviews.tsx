import { Button, Flex } from "antd";
import { X } from "lucide-react";
import { useTranslation } from "react-i18next";

import type { SelectedChatImage } from "#/page/ai_chat/hooks/useChatImages.ts";
import { tokens } from "#/theme/tokens.ts";
import { ChatImageThumbnail } from "##/src/page/ai_chat/components/image/ChatImageThumbnail.tsx";

type Props = {
  images: SelectedChatImage[];
  onRemove: (id: string) => void;
};

/** Thumbnails of the images selected for the next message, each removable. */
export const ChatImagePreviews = ({ images, onRemove }: Props) => {
  const { t } = useTranslation("aiChat");

  if (images.length === 0) return null;

  return (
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
            onClick={() => onRemove(id)}
            style={{ position: "absolute", top: 0, right: 0 }}
          />
        </div>
      ))}
    </Flex>
  );
};
