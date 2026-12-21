import {
  createBrowserRouter,
  createRoutesFromElements,
  Route,
  RouterProvider,
} from "react-router";

import { AdminUserRecipesPage } from "#/page/admin/AdminUserRecipesPage.tsx";
import { AdminUsersPage } from "#/page/admin/AdminUsersPage.tsx";
import FeedPage from "#/page/feed/FeedPage.tsx";
import MealPreppingPage from "#/page/meal-prepping/ShoppingListPage.tsx";
import { ProfilePage } from "#/page/profile/ProfilePage.tsx";
import { RecipeOverviewPage } from "#/page/recipe/overview/RecipeOverviewPage.tsx";
import { RecipeCreationPage } from "#/page/recipe_creation/RecipeCreationPage.tsx";
import { RecipeSearchPage } from "#/page/recipe_search/RecipeSearchPage.tsx";
import ShoppingListPage from "#/page/shopping-list/ShoppingListPage.tsx";
import { TestPage } from "#/page/test/TestPage.tsx";

import { AI_CHAT_HANDLE } from "./common/hooks/useAiChatCurrentView.ts";
import { ComponentsDocsPage } from "./page/docs/ComponentsDocsPage.tsx";
import { DocsPage } from "./page/docs/DocsPage.tsx";
import { FolderPage } from "./page/folders/FolderPage.tsx";
import { RootLayout } from "./page/layout/RootLayout.tsx";

const router = createBrowserRouter(
  createRoutesFromElements(
    <Route element={<RootLayout />}>
      <Route
        path={"/"}
        element={<FeedPage />}
        handle={AI_CHAT_HANDLE.generic}
      />
      <Route path={"/my-recipes"} element={<FolderPage />} />
      <Route
        path={"/recipe/:id"}
        element={<RecipeOverviewPage />}
        handle={AI_CHAT_HANDLE.recipe}
      />
      <Route path={"/recipe-search"} element={<RecipeSearchPage />} />
      <Route path={"/recipe-creation"} element={<RecipeCreationPage />} />
      <Route path={"/meal-prepping"} element={<MealPreppingPage />} />
      <Route path={"/shopping-list"} element={<ShoppingListPage />} />
      <Route path={"/profile"} element={<ProfilePage />} />
      <Route path={"/admin"} element={<AdminUsersPage />} />
      <Route path={"/admin/users/:userId"} element={<AdminUserRecipesPage />} />

      <Route path={"/test"} element={<TestPage />} />
      <Route path={"/docs"} element={<DocsPage />} />
      <Route path={"/docs/components"} element={<ComponentsDocsPage />} />
    </Route>,
  ),
);

export const AllRoutes = () => <RouterProvider router={router} />;
