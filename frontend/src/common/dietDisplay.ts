import { Carrot, Drumstick, Fish, type LucideIcon, Vegan } from "lucide-react";

import { Diet } from "#/generated/interface-api.ts";
import { tokens } from "#/theme/tokens.ts";

export const DIET_ICONS: Record<Diet, LucideIcon> = {
  [Diet.VEGAN]: Vegan,
  [Diet.VEGETARIAN]: Carrot,
  [Diet.PESCATARIAN]: Fish,
  [Diet.OMNIVORE]: Drumstick,
};

export const DIET_COLORS: Record<Diet, string> = {
  [Diet.VEGAN]: tokens.color.diet.vegan,
  [Diet.VEGETARIAN]: tokens.color.diet.vegetarian,
  [Diet.PESCATARIAN]: tokens.color.diet.pescatarian,
  [Diet.OMNIVORE]: tokens.color.diet.omnivore,
};
