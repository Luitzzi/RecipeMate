import {
  ChatUiControllerClient,
  FolderUiControllerClient,
  type HttpClient,
  ImageUiControllerClient,
  IngredientUiControllerClient,
  RecipeRatingUiControllerClient,
  RecipeUiControllerClient,
  UserUiControllerClient,
} from "#/generated/interface-api.ts";

export const createApi = (httpClient: HttpClient) => ({
  chat: new ChatUiControllerClient(httpClient),
  folder: new FolderUiControllerClient(httpClient),
  image: new ImageUiControllerClient(httpClient),
  ingredient: new IngredientUiControllerClient(httpClient),
  recipe: new RecipeUiControllerClient(httpClient),
  recipeRating: new RecipeRatingUiControllerClient(httpClient),
  user: new UserUiControllerClient(httpClient),
});

export type Api = ReturnType<typeof createApi>;
