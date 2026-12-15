import { App } from "antd";
import { useState } from "react";
import { useTranslation } from "react-i18next";

import { useApi } from "#/api/apiContext.ts";
import { useMutation } from "#/common/hooks/useMutation.ts";
import { useNotification } from "#/common/hooks/useNotification.tsx";
import type { FolderUiDTO } from "#/generated/interface-api.ts";
import { FolderModal } from "#/page/folders/components/FolderModal.tsx";

type UseFolderActionsOptions = {
  onChanged: () => void;
};

export const useFolderActions = ({ onChanged }: UseFolderActionsOptions) => {
  const { t } = useTranslation(["folders", "common"]);
  const api = useApi();
  const notify = useNotification();
  const { modal } = App.useApp();

  const [open, setOpen] = useState(false);
  const [folder, setFolder] = useState<FolderUiDTO>(); // useState to avoid text flicker when closing
  const editMode = folder !== undefined;

  const [saveFolder, , saving] = useMutation(
    (values: { name: string; imageKey?: string }) =>
      editMode
        ? api.folderApi.update(folder.id!, { ...folder, ...values })
        : api.folderApi.create(values),
  );

  const submit = (values: { name: string; imageKey?: string }) =>
    saveFolder(values)
      .then((saved) => {
        notify.success({
          title: editMode
            ? t("saved", { name: saved.name })
            : t("created", { name: saved.name }),
        });
        setOpen(false);
        onChanged();
      })
      .catch((error: Error) =>
        notify.error({
          title: editMode ? t("saveFailed") : t("createFailed"),
          description: error.message,
        }),
      );

  const confirmDelete = (folderToDelete: FolderUiDTO) => {
    modal.confirm({
      title: t("deleteConfirm", { name: folderToDelete.name }),
      okText: t("common:buttons.delete"),
      okButtonProps: { danger: true },
      cancelText: t("common:buttons.cancel"),
      onOk: () =>
        api.folderApi
          .delete(folderToDelete.id!)
          .then(() => onChanged())
          .catch((error) =>
            notify.error({
              title: t("deleteFailed"),
              description: error.message,
            }),
          ),
    });
  };

  const Modal = (
    <FolderModal
      open={open}
      editMode={editMode}
      saving={saving}
      initialFolder={folder}
      onSubmit={submit}
      onCancel={() => setOpen(false)}
    />
  );

  return {
    openCreate: () => {
      setFolder(undefined);
      setOpen(true);
    },
    openEdit: (folderToEdit: FolderUiDTO) => {
      setFolder(folderToEdit);
      setOpen(true);
    },
    confirmDelete,
    Modal,
  };
};
