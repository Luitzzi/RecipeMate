import { Alert, Flex, Result, Spin } from "antd";
import { useParams } from "react-router";

import { SectionHeader } from "#/common/components/SectionHeader.tsx";
import { RecipeCreationForm } from "#/page/recipe_creation/components/RecipeCreationForm.tsx";
import { useRecipeFormValues } from "#/page/recipe_creation/hooks/useRecipeFormValues.ts";
import { tokens } from "#/theme/tokens.ts";

export const RecipeCreationPage = () => {
  const { id } = useParams();
  // Without id a new recipe is created
  const recipeId = id !== undefined ? Number(id) : undefined;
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

    // The form takes its initial values only once, so it is rendered after they are loaded
    return (
      <RecipeCreationForm
        id={recipeId}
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
            "Dieses Rezept gehört dir nicht. Beim Speichern wird eine eigene Kopie mit deinen Änderungen erstellt."
          }
          style={{ marginBottom: tokens.margin.medium }}
        />
      )}
      {renderForm()}
    </Flex>
  );
};
