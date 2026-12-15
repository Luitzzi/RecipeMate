import dayjs from "dayjs";
import { useEffect, useState } from "react";
import { useTranslation } from "react-i18next";

import { useApi } from "#/api/apiContext.ts";
import { HttpError } from "#/api/HttpError.ts";
import { useMutation } from "#/common/hooks/useMutation.ts";
import { useNotification } from "#/common/hooks/useNotification.tsx";
import type { RecipeRatingUiDTO } from "#/generated/interface-api.ts";

const PAGE_SIZE = 20;

/** Ratings of a recipe: the current user's own rating and the paginated ratings of all users. */
export const useRecipeRatings = (
  recipeId: number,
  /** Average of the loaded recipe, used until the own rating changes. */
  initialAverage?: number,
) => {
  const { t } = useTranslation("recipeOverview");
  const api = useApi();
  const notify = useNotification();

  const [ratings, setRatings] = useState<RecipeRatingUiDTO[]>([]);
  const [ownRating, setOwnRating] = useState<RecipeRatingUiDTO>();
  /** Average after changing the own rating, the recipe only has the average of the initial load. */
  const [updatedAverage, setUpdatedAverage] = useState<{
    recipeId: number;
    value?: number;
  }>();

  const [fetchPage, ratingPage, loading, loadError] = useMutation(
    (page: number) =>
      api.recipeRating.getAll(recipeId, { page, size: PAGE_SIZE }),
  );
  const [putOwn, , saving] = useMutation((rating: RecipeRatingUiDTO) =>
    api.recipeRating.putOwn(recipeId, rating),
  );
  const [deleteOwn] = useMutation(() => api.recipeRating.deleteOwn(recipeId));

  const hasMore =
    !!ratingPage && !loadError && ratingPage.page + 1 < ratingPage.totalPages;

  const notifyLoadError = (error: Error) =>
    notify.error({
      title: t("ratings.loadFailed"),
      description: error.message,
    });

  const fetchOwn = () =>
    api.recipeRating
      .getOwn(recipeId)
      .then(setOwnRating)
      .catch((error) => {
        // 404: the user has not rated the recipe yet
        if (error instanceof HttpError && error.status === 404) {
          setOwnRating(undefined);
        } else {
          throw error;
        }
      });

  const reloadRatings = () =>
    fetchPage(0).then((result) => setRatings(result.content));

  const loadMore = () =>
    fetchPage(ratingPage!.page + 1)
      .then((result) =>
        setRatings((previous) => [...previous, ...result.content]),
      )
      .catch(notifyLoadError);

  /** Reloads the list and the average after the own rating changed. */
  const refreshAfterChange = () =>
    Promise.all([
      reloadRatings(),
      api.recipe
        .get(recipeId)
        .then((recipe) =>
          setUpdatedAverage({ recipeId, value: recipe.averageRating }),
        ),
    ]).catch(notifyLoadError);

  /** @return Whether the rating was saved */
  const save = (rating: number, comment: string) =>
    putOwn({
      rating,
      comment: comment.trim(),
      date: dayjs().format("YYYY-MM-DD"),
      recipeId,
    })
      .then((saved) => {
        setOwnRating(saved);
        notify.success({ title: t("ratings.saved") });
        refreshAfterChange();
        return true;
      })
      .catch((error: Error) => {
        notify.error({
          title: t("ratings.saveFailed"),
          description: error.message,
        });
        return false;
      });

  /** @return Whether the rating was deleted */
  const remove = () =>
    deleteOwn()
      .then(() => {
        setOwnRating(undefined);
        notify.success({ title: t("ratings.deleted") });
        refreshAfterChange();
        return true;
      })
      .catch((error: Error) => {
        notify.error({
          title: t("ratings.deleteFailed"),
          description: error.message,
        });
        return false;
      });

  useEffect(() => {
    Promise.all([reloadRatings(), fetchOwn()]).catch(notifyLoadError);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [recipeId]);

  // The own rating is shown first, separately from the others
  const otherRatings = ownRating?.username
    ? ratings.filter((rating) => rating.username !== ownRating.username)
    : ratings;

  return {
    otherRatings,
    ownRating,
    averageRating:
      updatedAverage?.recipeId === recipeId
        ? updatedAverage.value
        : initialAverage,
    totalCount: ratingPage?.totalElements ?? 0,
    loading,
    hasMore,
    loadMore,
    save,
    saving,
    remove,
  };
};

export type RecipeRatingsState = ReturnType<typeof useRecipeRatings>;
