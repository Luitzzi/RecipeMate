import {
  DeleteOutlined,
  EditOutlined,
  FolderOutlined,
  MoreOutlined,
} from "@ant-design/icons";
import { useTranslation } from "react-i18next";

import { MediaCard } from "#/common/components/MediaCard.tsx";
import type { FolderUiDTO } from "#/generated/interface-api.ts";

export type FolderCardProps = {
  folder: FolderUiDTO;
  imageUrl?: string;
  onOpen?: (folder: FolderUiDTO) => void;
  onEdit?: (folder: FolderUiDTO) => void;
  onDelete?: (folder: FolderUiDTO) => void;
};

export const FolderCard = ({
  folder,
  imageUrl,
  onOpen,
  onEdit,
  onDelete,
}: FolderCardProps) => {
  const { t } = useTranslation(["folders", "common"]);

  return (
    <MediaCard
      title={folder.name}
      imageUrl={imageUrl}
      meta={[{ text: t("folder"), icon: <FolderOutlined /> }]}
      onClick={() => onOpen?.(folder)}
      actions={[
        {
          key: "more",
          icon: <MoreOutlined />,
          menu: [
            {
              key: "edit",
              icon: <EditOutlined />,
              label: t("common:buttons.edit"),
              onClick: () => onEdit?.(folder),
            },
            {
              key: "delete",
              icon: <DeleteOutlined />,
              label: t("common:buttons.delete"),
              danger: true,
              onClick: () => onDelete?.(folder),
            },
          ],
        },
      ]}
    />
  );
};
