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
  chat: new ChatUiControllerClient(httpClient),
  folder: new FolderUiControllerClient(httpClient),
  image: new ImageUiControllerClient(httpClient),
  ingredient: new IngredientUiControllerClient(httpClient),
  mealPrepping: new MealPrepUiControllerClient(httpClient),
  recipe: new RecipeUiControllerClient(httpClient),
  user: new UserUiControllerClient(httpClient),
  feed: new FeedUiControllerClient(httpClient),
});

export type Api = ReturnType<typeof createApi>;
