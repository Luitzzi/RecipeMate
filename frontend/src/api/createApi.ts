import {
  ChatUiControllerClient,
  FolderUiControllerClient,
  type HttpClient,
  ImageUiControllerClient,
  IngredientUiControllerClient,
  MealPrepUiControllerClient,
  RecipeRatingUiControllerClient,
  RecipeUiControllerClient,
  UserUiControllerClient,
  FeedUiControllerClient,
} from "#/generated/interface-api.ts";

export const createApi = (httpClient: HttpClient) => ({
  chatApi: new ChatUiControllerClient(httpClient),
  folderApi: new FolderUiControllerClient(httpClient),
  imageApi: new ImageUiControllerClient(httpClient),
  ingredientApi: new IngredientUiControllerClient(httpClient),
  recipeApi: new RecipeUiControllerClient(httpClient),
  userApi: new UserUiControllerClient(httpClient),
  mealPrepApi: new MealPrepUiControllerClient(httpClient),
  feedApi: new FeedUiControllerClient(httpClient),
  recipeRating: new RecipeRatingUiControllerClient(httpClient),
});

export type Api = ReturnType<typeof createApi>;
