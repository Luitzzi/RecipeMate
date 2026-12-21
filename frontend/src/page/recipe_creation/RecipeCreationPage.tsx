import { Alert, Flex, Result, Spin } from "antd";
import { useLocation, useParams } from "react-router";

import { SectionHeader } from "#/common/components/SectionHeader.tsx";
import { RecipeCreationForm } from "#/page/recipe_creation/components/RecipeCreationForm.tsx";
import { useRecipeFormValues } from "#/page/recipe_creation/hooks/useRecipeFormValues.ts";
import { tokens } from "#/theme/tokens.ts";

export const RecipeCreationPage = () => {
  const { id } = useParams();
  // Without id a new recipe is created
  const recipeId = id !== undefined ? Number(id) : undefined;
  // The folder the recipe was opened from, set by the search
  const folderId = (useLocation().state as { folderId?: number } | null)
    ?.folderId;
  const [formData, , error] = useRecipeFormValues(recipeId);

  const renderForm = () => {
    if (error) {
      return (
        <Result status="error" title="Rezept konnte nicht geladen werden" />
      );
    }

    if (!formData) {
      return (
        <Flex align="center" justify="center" style={{ height: "50vh" }}>
          <Spin />
        </Flex>
      );
    }

    // A recipe of someone else is replaced by its copy in the folder it was opened from
    if (formData.copyOnSave && folderId === undefined) {
      return (
        <Result
          status="info"
          title="Dieses Rezept kann nur aus einem Ordner heraus bearbeitet werden"
        />
      );
    }

    // The form takes its initial values only once, so it is rendered after they are loaded
    return (
      <RecipeCreationForm
        id={recipeId}
        folderId={folderId}
        copyOnSave={formData.copyOnSave}
        initialValues={formData.initialValues}
      />
    );
  };

  return (
    <Flex vertical style={{ minHeight: "100%" }}>
      <SectionHeader
        title={
          recipeId === undefined ? "Rezept Erstellung" : "Rezept Bearbeiten"
        }
      />
      {formData?.copyOnSave && (
        <Alert
          type={"info"}
          showIcon
          title={
            "Dieses Rezept gehört dir nicht. Beim Speichern wird eine eigene Kopie mit deinen Änderungen erstellt, die das Rezept im Ordner ersetzt."
          }
          style={{ marginBottom: tokens.margin.medium }}
        />
      )}
      {renderForm()}
    </Flex>
  );
};
