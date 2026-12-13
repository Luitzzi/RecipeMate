import { Form, type FormInstance } from "antd";
import { useEffect, useState } from "react";

import { Diet } from "#/generated/interface-api.ts";
import { toLeastStrictDiet } from "#/page/recipe_creation/utils/dietUtils.ts";
import {
  CATEGORY_VALUES_FIELDS,
  type IngredientFormValues,
  RECIPE_CREATION_FORM_FIELDS,
  type RecipeCreationFormValues,
} from "#/page/recipe_creation/utils/recipeCreationFormUtils.ts";

/**
 * Keeps the diet field in line with the ingredients, vegan without any. A diet
 * chosen by the user is kept, unless the ingredients require a less strict one.
 */
export const useDietSelection = (
  form: FormInstance<RecipeCreationFormValues>,
) => {
  const [chosenDiet, setChosenDiet] = useState<Diet>();
  const ingredients: IngredientFormValues[] | undefined = Form.useWatch(
    RECIPE_CREATION_FORM_FIELDS.ingredients,
    form,
  );
  // Custom ingredients have no diet info and therefore do not restrict the diet
  const requiredDiet =
    toLeastStrictDiet(
      (ingredients ?? []).map((value) => value?.ingredient?.dietInfo),
    ) ?? Diet.VEGAN;
  const diet = toLeastStrictDiet([chosenDiet, requiredDiet]);

  useEffect(() => {
    form.setFields([
      {
        name: [
          RECIPE_CREATION_FORM_FIELDS.categories,
          CATEGORY_VALUES_FIELDS.diet,
        ],
        value: diet,
        // removes the "required" error of a previous submit
        errors: [],
      },
    ]);
  }, [form, diet]);

  return { requiredDiet, chooseDiet: setChosenDiet };
};
