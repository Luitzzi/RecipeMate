import { Diet } from "#/generated/interface-api.ts";

/** Each diet includes all diets before it. */
const DIET_ORDER: Diet[] = [
  Diet.VEGAN,
  Diet.VEGETARIAN,
  Diet.PESCATARIAN,
  Diet.OMNIVORE,
];

export const isStricterDiet = (diet: Diet, other: Diet): boolean =>
  DIET_ORDER.indexOf(diet) < DIET_ORDER.indexOf(other);

/** The least strict of the diets, undefined if none is given. */
export const toLeastStrictDiet = (
  ingredientDietInfos: (Diet | undefined)[],
): Diet | undefined => {
  return ingredientDietInfos.reduce<Diet | undefined>((result, diet) => {
    if (diet === undefined) return result;
    if (result === undefined || isStricterDiet(result, diet)) return diet;
    return result;
  }, undefined);
};
