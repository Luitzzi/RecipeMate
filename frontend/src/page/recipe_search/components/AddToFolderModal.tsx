import { FolderAddOutlined, FolderOutlined } from "@ant-design/icons";
import { Button, Empty, Flex, Modal } from "antd";
import { useState } from "react";
import { useTranslation } from "react-i18next";

import { useApi } from "#/api/apiContext.ts";
import { useEffectOnce } from "#/common/hooks/useEffectOnce.ts";
import { useMutation } from "#/common/hooks/useMutation.ts";
import { useNotification } from "#/common/hooks/useNotification.tsx";
import type { FolderUiDTO } from "#/generated/interface-api.ts";
import { useFolderActions } from "#/page/folders/hooks/useFolderActions.tsx";
import { tokens } from "#/theme/tokens.ts";

const FOLDERS_PER_PAGE = 20;

export type AddToFolderModalProps = {
  open: boolean;
  onSelect: (folder: FolderUiDTO) => void;
  onCancel: () => void;
};

/** Lists the folders of the user, a click on a folder selects it. New folders can be created. */
export const AddToFolderModal = ({
  open,
  onSelect,
  onCancel,
}: AddToFolderModalProps) => {
  const { t } = useTranslation("folders");
  const api = useApi();
  const notify = useNotification();
  const [folders, setFolders] = useState<FolderUiDTO[]>([]);

  const [fetchFolders, folderPage, loading] = useMutation((page: number) =>
    api.folderApi.getAll({ page, size: FOLDERS_PER_PAGE }),
  );
  const hasMore = !!folderPage && folderPage.page + 1 < folderPage.totalPages;

  const load = (page: number) =>
    fetchFolders(page)
      .then((result) =>
        setFolders((previous) =>
          page === 0 ? result.content : [...previous, ...result.content],
        ),
      )
      .catch((error: Error) =>
        notify.error({ title: t("loadFailed"), description: error.message }),
      );

  useEffectOnce(() => {
    load(0);
  });

  // A created folder is shown in the list, the user then selects it
  const folderActions = useFolderActions({ onChanged: () => load(0) });

  return (
    <>
      <Modal
        open={open}
        title={t("addRecipe.title")}
        footer={null}
        onCancel={onCancel}
      >
        <Flex vertical gap={tokens.gap.small}>
          <Button
            type={"dashed"}
            block
            icon={<FolderAddOutlined />}
            onClick={folderActions.openCreate}
          >
            {t("newFolder")}
          </Button>

          {folders.length === 0 && !loading ? (
            <Empty
              image={Empty.PRESENTED_IMAGE_SIMPLE}
              description={t("empty")}
            />
          ) : (
            folders.map((folder) => (
              <Button
                key={folder.id}
                block
                icon={<FolderOutlined />}
                style={{ justifyContent: "flex-start" }}
                onClick={() => onSelect(folder)}
              >
                {folder.name}
              </Button>
            ))
          )}
          {hasMore && (
            <Button
              type={"link"}
              loading={loading}
              onClick={() => load(folderPage.page + 1)}
            >
              {t("addRecipe.loadMore")}
            </Button>
          )}
        </Flex>
      </Modal>

      {/* Opens on top of the modal above */}
      {folderActions.Modal}
    </>
  );
};
