import {
  DeleteOutlined,
  EditOutlined,
  FolderOutlined,
  MoreOutlined,
} from "@ant-design/icons";
import { useState } from "react";
import { useTranslation } from "react-i18next";

import { useApi } from "#/api/apiContext.ts";
import type { CardAction } from "#/common/components/CardActionButton.tsx";
import { useNotification } from "#/common/hooks/useNotification.tsx";
import type { FolderUiDTO, RecipeUiDTO } from "#/generated/interface-api.ts";
import { AddToFolderModal } from "#/page/recipe_search/components/AddToFolderModal.tsx";
import { useNavigate } from "react-router";

/** Where the search was opened from: the recipe feed or a folder ("My recipes") */
export type RecipeSearchPath = "feed" | "folder";

/**
 * The corner action of a recipe card depends on where the search was opened:
 * from the feed a recipe can be added to a folder, from a folder it can be edited and deleted.
 */
export const useRecipeCornerActions = (
  path: RecipeSearchPath,
  /** The folder the recipes are shown in. Editing a recipe of someone else replaces it there. */
  folderId?: number,
) => {
  const { t } = useTranslation(["common", "folders"]);
  const api = useApi();
  const navigate = useNavigate();
  const notify = useNotification();
  const [recipeIdToAdd, setRecipeIdToAdd] = useState<number>();
  const [modalOpen, setModalOpen] = useState(false);

  const addToFolder = (folder: FolderUiDTO) =>
    api.folderApi
      .addRecipe(folder.id!, recipeIdToAdd!)
      .then(() =>
        notify.success({
          title: t("folders:addRecipe.added", { name: folder.name }),
        }),
      )
      .catch((error: Error) =>
        notify.error({
          title: t("folders:addRecipe.failed"),
          description: error.message,
        }),
      )
      .finally(() => setModalOpen(false));

  // TODO: the backend has no endpoints to update or delete a recipe yet
  const notifyNotAvailable = () =>
    notify.info({ title: t("recipeCard.comingSoon") });

  const getAction = (recipe: Pick<RecipeUiDTO, "id">): CardAction =>
    path === "feed"
      ? {
          icon: <FolderOutlined />,
          ariaLabel: t("folders:addRecipe.title"),
          onClick: () => {
            setRecipeIdToAdd(recipe.id);
            setModalOpen(true);
          },
        }
      : {
          icon: <MoreOutlined />,
          ariaLabel: t("recipeCard.menu"),
          menu: [
            {
              key: "edit",
              icon: <EditOutlined />,
              label: t("buttons.edit"),
              onClick: () =>
                navigate("/edit/" + recipe.id, { state: { folderId } }),
            },
            {
              key: "delete",
              icon: <DeleteOutlined />,
              label: t("buttons.delete"),
              danger: true,
              onClick: notifyNotAvailable,
            },
          ],
        };

  return {
    getAction,
    // Mounted only for the modal's lifetime, so the folders are loaded fresh on every open
    Modal:
      path === "feed" && modalOpen ? (
        <AddToFolderModal
          open
          onSelect={addToFolder}
          onCancel={() => setModalOpen(false)}
        />
      ) : null,
  };
};
