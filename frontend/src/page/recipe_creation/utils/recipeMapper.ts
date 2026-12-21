import type { UploadFile } from "antd";

import { toSelectOptions } from "#/common/components/input/SelectOption.ts";
import {
  Diet,
  HeatLevel,
  type ImageUrlUiDTO,
  type IngredientUiDTO,
  Language,
  OvenMode,
  type OvenStepDTO,
  type PrepareStepDTO,
  type RecipeIngredientUiDTO,
  type RecipeStepDTOUnion,
  type RecipeUiDTO,
  StepMethod,
} from "#/generated/interface-api.ts";
import type {
  IngredientFormValues,
  RecipeCreationFormValues,
  UploadedImageResponse,
} from "#/page/recipe_creation/utils/recipeCreationFormUtils.ts";

export const toRecipeUiDTO = (
  formValues: RecipeCreationFormValues,
): RecipeUiDTO => ({
  title: formValues.title as string,
  description: formValues.description as string,
  cookTimeInMinutes: formValues.cookTimeInMinutes as number,
  difficulty: formValues.difficulty as number,
  ingredients: formValues.ingredients.map(toRecipeIngredient),
  imageKeys: formValues.images
    .filter((image) => image.response !== undefined)
    .flatMap((image) => image.response!.key),
  note: formValues.note as string,
  sourceUrl: formValues.sourceUrl,
  steps: formValues.steps.map(toRecipeStep),

  diet: formValues.categories.diet as Diet,
  cuisines: formValues.categories.cuisine,
  properties: formValues.categories.properties,
  language: Language.EN, // TODO LGE/FDA: Retrieve language from the context
});

export const toRecipeCreationFormValues = (
  recipe: RecipeUiDTO,
  imageUrls: ImageUrlUiDTO[],
): RecipeCreationFormValues => ({
  title: recipe.title,
  description: recipe.description,
  cookTimeInMinutes: recipe.cookTimeInMinutes,
  difficulty: recipe.difficulty,
  note: recipe.note,
  sourceUrl: recipe.sourceUrl,
  images: imageUrls.map((image) => toUploadedImage(image)),
  ingredients: recipe.ingredients.map(toIngredientFormValues),
  categories: {
    diet: recipe.diet,
    cuisine: recipe.cuisines,
    properties: recipe.properties,
  },
  steps: recipe.steps,
});

// Looks like a finished upload, so `toRecipeUiDTO` keeps the image via its response key
const toUploadedImage = (
  image: ImageUrlUiDTO,
): UploadFile<UploadedImageResponse> => ({
  uid: image.key,
  name: image.key,
  status: "done",
  url: image.url,
  response: { key: image.key },
});

const toIngredientFormValues = (
  recipeIngredient: RecipeIngredientUiDTO,
): IngredientFormValues => ({
  ingredient: recipeIngredient.ingredient,
  amount: recipeIngredient.amount,
  unit: recipeIngredient.unit,
});

const toRecipeIngredient = (
  ingredientFormValues: IngredientFormValues,
): RecipeIngredientUiDTO => ({
  ingredient: ingredientFormValues.ingredient as IngredientUiDTO,
  amount: ingredientFormValues.amount,
  unit: ingredientFormValues.unit,
});

const toRecipeStep = (
  step: Partial<RecipeStepDTOUnion>,
): RecipeStepDTOUnion => {
  switch (step.stepMethod) {
    case StepMethod.PREPARE:
      return {
        stepMethod: step.stepMethod,
        description: step.description as string,
      } satisfies PrepareStepDTO;
    case StepMethod.OVEN:
      return {
        stepMethod: step.stepMethod,
        description: step.description as string,
        temperatureC: step.temperatureC as number,
        ovenMode: step.ovenMode as OvenMode,
        durationSeconds: step.durationSeconds,
        preheat: step.preheat as boolean,
      } satisfies OvenStepDTO;
    case StepMethod.STOVE:
      return {
        stepMethod: step.stepMethod,
        description: step.description as string,
        heatLevel: step.heatLevel as HeatLevel,
      };
    default:
      throw new Error("Unhandled step discriminator: " + step.stepMethod);
  }
};

type Difficulty = 1 | 2 | 3 | 4;
const DIFFICULTY_LABELS: Record<Difficulty, string> = {
  1: "Commi",
  2: "Line cook",
  3: "Sous-chef",
  4: "Chef",
};

export const DIFFICULTY_OPTIONS = toSelectOptions<Difficulty, Difficulty>(
  [1, 2, 3, 4],
  (num) => num,
  (num) => DIFFICULTY_LABELS[num],
);
