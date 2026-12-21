import { tokens } from "#/theme/tokens.ts";

const THUMBNAIL_SIZE = tokens.controlHeight.large * 2;

type Props = {
  src: string;
  alt: string;
};

/** Square thumbnail of an image sent in the chat. */
export const ChatImageThumbnail = ({ src, alt }: Props) => (
  <img
    src={src}
    alt={alt}
    style={{
      width: THUMBNAIL_SIZE,
      height: THUMBNAIL_SIZE,
      objectFit: "cover",
      borderRadius: tokens.radius.medium,
      display: "block",
    }}
  />
);
