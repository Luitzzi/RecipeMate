import {
  ChatUiControllerClient,
  FolderUiControllerClient,
  type HttpClient,
  ImageUiControllerClient,
  IngredientUiControllerClient,
  MealPrepUiControllerClient,
  RecipeUiControllerClient,
  ShoppingListUiControllerClient,
  UserUiControllerClient,
  FeedUiControllerClient,
} from "#/generated/interface-api.ts";

export const createApi = (httpClient: HttpClient) => ({
  chat: new ChatUiControllerClient(httpClient),
  folder: new FolderUiControllerClient(httpClient),
  image: new ImageUiControllerClient(httpClient),
  ingredient: new IngredientUiControllerClient(httpClient),
  mealPrepping: new MealPrepUiControllerClient(httpClient),
  recipe: new RecipeUiControllerClient(httpClient),
  shoppingList: new ShoppingListUiControllerClient(httpClient),
  user: new UserUiControllerClient(httpClient),
  feed: new FeedUiControllerClient(httpClient),
});

export type Api = ReturnType<typeof createApi>;
