import {
  ChatUiControllerClient,
  FolderUiControllerClient,
  ImageUiControllerClient,
  IngredientUiControllerClient,
  MealPrepUiControllerClient,
  RecipeUiControllerClient,
  UserUiControllerClient,
  type HttpClient,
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
});

export type Api = ReturnType<typeof createApi>;
