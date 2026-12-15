import {
  ChatUiControllerClient,
  FolderUiControllerClient,
  ImageUiControllerClient,
  IngredientUiControllerClient,
  RecipeUiControllerClient,
  UserUiControllerClient,
  type HttpClient,
} from "#/generated/interface-api.ts";

export const createApi = (httpClient: HttpClient) => ({
  chatApi: new ChatUiControllerClient(httpClient),
  folderApi: new FolderUiControllerClient(httpClient),
  imageApi: new ImageUiControllerClient(httpClient),
  ingredientApi: new IngredientUiControllerClient(httpClient),
  recipeApi: new RecipeUiControllerClient(httpClient),
  userApi: new UserUiControllerClient(httpClient),
});

export type Api = ReturnType<typeof createApi>;
