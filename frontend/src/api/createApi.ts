import {
  AdminUiControllerClient,
  ChatUiControllerClient,
  FolderUiControllerClient,
  type HttpClient,
  ImageUiControllerClient,
  IngredientUiControllerClient,
  MealPrepUiControllerClient,
  RecipeRatingUiControllerClient,
  RecipeUiControllerClient,
  ShoppingListUiControllerClient,
  UserUiControllerClient,
  FeedUiControllerClient,
} from "#/generated/interface-api.ts";

export const createApi = (httpClient: HttpClient) => ({
  admin: new AdminUiControllerClient(httpClient),
  chat: new ChatUiControllerClient(httpClient),
  folder: new FolderUiControllerClient(httpClient),
  image: new ImageUiControllerClient(httpClient),
  ingredient: new IngredientUiControllerClient(httpClient),
  recipe: new RecipeUiControllerClient(httpClient),
  shoppingList: new ShoppingListUiControllerClient(httpClient),
  user: new UserUiControllerClient(httpClient),
  mealPrep: new MealPrepUiControllerClient(httpClient),
  feed: new FeedUiControllerClient(httpClient),
  recipeRating: new RecipeRatingUiControllerClient(httpClient),
});

export type Api = ReturnType<typeof createApi>;
