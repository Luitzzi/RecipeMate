import { UploadOutlined } from "@ant-design/icons";
import {
  Button,
  Flex,
  Form,
  Input,
  InputNumber,
  Select,
  Upload,
  type UploadFile,
} from "antd";
import { useNavigate } from "react-router";

import { useApi } from "#/api/apiContext.ts";
import { SectionHeader } from "#/common/components/SectionHeader.tsx";
import {
  CUISINE_OPTIONS,
  RECIPE_PROPERTY_OPTIONS,
} from "#/common/enumOptions.ts";
import { useImageUpload } from "#/common/hooks/useImageUpload.ts";
import { useNotification } from "#/common/hooks/useNotification.tsx";
import {
  ALLOWED_IMAGE_TYPES,
  MAX_IMAGE_AMOUNT,
} from "#/common/imageUploadUtils.ts";
import { DietSelect } from "#/page/recipe_creation/components/DietSelect.tsx";
import { IngredientSelectionList } from "#/page/recipe_creation/components/IngredientSelectionList.tsx";
import { StepsList } from "#/page/recipe_creation/components/StepsList.tsx";
import { useDietSelection } from "#/page/recipe_creation/hooks/useDietSelection.ts";
import {
  CATEGORY_VALUES_FIELDS,
  RECIPE_CREATION_FORM_FIELDS,
  type RecipeCreationFormValues,
} from "#/page/recipe_creation/utils/recipeCreationFormUtils.ts";
import {
  DIFFICULTY_OPTIONS,
  toRecipeUiDTO,
} from "#/page/recipe_creation/utils/recipeMapper.ts";
import { tokens } from "#/theme/tokens.ts";

export type RecipeCreationFormProps = {
  /** Id of the recipe to edit, undefined to create a new one */
  id: number | undefined;
  /** Saving creates a copy of the recipe for the user instead of updating it */
  copyOnSave?: boolean;
  /** The folder in which the copy replaces the recipe. Required if `copyOnSave` is set. */
  folderId?: number;
  initialValues: RecipeCreationFormValues;
};

export const RecipeCreationForm = ({
  id,
  copyOnSave = false,
  folderId,
  initialValues,
}: RecipeCreationFormProps) => {
  const [form] = Form.useForm<RecipeCreationFormValues>();
  const { ingredientApi, recipeApi } = useApi();
  const notify = useNotification();
  const navigate = useNavigate();
  const { requiredDiet, chooseDiet } = useDietSelection(form);

  const images: UploadFile[] =
    Form.useWatch(RECIPE_CREATION_FORM_FIELDS.images, form) ?? [];
  // Derived from the file list, because the mutation state is shared by parallel uploads
  const isUploading = images.some((image) => image.status === "uploading");
  const { beforeUpload, customRequest } = useImageUpload();

  const saveRecipe = () => {
    const formValues = form.getFieldsValue(true);
    const resultingRecipe = toRecipeUiDTO(formValues);
    if (id !== undefined) {
      const save = copyOnSave
        ? recipeApi.copyAndModify(id, resultingRecipe, { folderId: folderId! })
        : recipeApi.update(id, resultingRecipe);
      save
        .then((updatedRecipe) => {
          notify.success({
            title: copyOnSave
              ? "Eine eigene Kopie des Rezepts wurde erstellt"
              : "Rezept wurde erfolgreich modifiziert",
          });
          navigate("/recipe/" + updatedRecipe.id);
        })
        .catch(() =>
          notify.error({ title: "Rezept-Modifizierung fehlgeschlagen" }),
        );
    } else {
      recipeApi
        .create(resultingRecipe)
        .then((createdRecipe) => {
          notify.success({ title: "Rezept wurde erfolgreich erstellt" });
          navigate("/recipe/" + createdRecipe.id);
        })
        .catch(() =>
          notify.error({ title: "Rezept-Erstellung fehlgeschlagen" }),
        );
    }
  };

  return (
    <Form
      form={form}
      layout={"vertical"}
      initialValues={initialValues}
      onFinish={saveRecipe}
      onFinishFailed={() =>
        notify.error({
          title: "Recipe creation failed",
          description: "Please fill out all input fields",
        })
      }
      style={{ flex: 1 }}
    >
      <Flex vertical gap={tokens.gap.small}>
        <Form.Item
          name={RECIPE_CREATION_FORM_FIELDS.title}
          rules={[
            { required: true, whitespace: true, message: "Enter a name" },
          ]}
          style={{ marginBottom: 0 }}
        >
          <Input placeholder={"Recipe Name"} />
        </Form.Item>
        <Form.Item
          name={RECIPE_CREATION_FORM_FIELDS.description}
          rules={[
            {
              required: true,
              whitespace: true,
              message: "Enter a description",
            },
          ]}
          style={{ marginBottom: 0 }}
        >
          <Input.TextArea placeholder={"Description"} />
        </Form.Item>

        <Form.Item
          name={RECIPE_CREATION_FORM_FIELDS.images}
          valuePropName={"fileList"}
          getValueFromEvent={(e) => (Array.isArray(e) ? e : e?.fileList)}
          style={{ marginBottom: 0 }}
        >
          <Upload
            listType={"picture"}
            accept={ALLOWED_IMAGE_TYPES.join(",")}
            maxCount={MAX_IMAGE_AMOUNT}
            beforeUpload={beforeUpload}
            customRequest={customRequest}
            styles={{
              root: {
                display: "flex",
                flexDirection: "column-reverse",
                gap: images.length > 0 ? tokens.gap.small : 0,
              },
              trigger: { width: "100%" },
            }}
          >
            {images.length < MAX_IMAGE_AMOUNT && (
              <Button
                block
                type={"dashed"}
                icon={<UploadOutlined />}
                loading={isUploading}
              >
                Add image
              </Button>
            )}
          </Upload>
        </Form.Item>
      </Flex>

      <SectionHeader title={"Ingredients"} />
      <IngredientSelectionList form={form} ingredientClient={ingredientApi} />

      <SectionHeader title={"Preferences"} />
      <Flex vertical gap={tokens.gap.small}>
        <Form.Item
          name={[
            RECIPE_CREATION_FORM_FIELDS.categories,
            CATEGORY_VALUES_FIELDS.diet,
          ]}
          rules={[{ required: true, message: "Select a diet" }]}
          style={{ marginBottom: 0 }}
        >
          <DietSelect requiredDiet={requiredDiet} onChoose={chooseDiet} />
        </Form.Item>

        <Flex gap={tokens.gap.small}>
          <Form.Item
            name={RECIPE_CREATION_FORM_FIELDS.cookTimeInMinutes}
            rules={[{ required: true, message: "Insert a cook time" }]}
            style={{ flex: 1, minWidth: 0, marginBottom: 0 }}
          >
            <InputNumber
              placeholder={"Cook time"}
              min={0}
              style={{ width: "100%" }}
            />
          </Form.Item>

          <Form.Item
            name={RECIPE_CREATION_FORM_FIELDS.difficulty}
            rules={[{ required: true, message: "Select a difficulty" }]}
            style={{ flex: 1, minWidth: 0, marginBottom: 0 }}
          >
            <Select placeholder={"Difficulty"} options={DIFFICULTY_OPTIONS} />
          </Form.Item>
        </Flex>

        <Form.Item
          name={[
            RECIPE_CREATION_FORM_FIELDS.categories,
            CATEGORY_VALUES_FIELDS.cuisine,
          ]}
          style={{ marginBottom: 0 }}
        >
          <Select
            mode={"multiple"}
            allowClear
            placeholder={"Cuisines"}
            options={CUISINE_OPTIONS}
          />
        </Form.Item>
        <Form.Item
          name={[
            RECIPE_CREATION_FORM_FIELDS.categories,
            CATEGORY_VALUES_FIELDS.properties,
          ]}
          style={{ marginBottom: 0 }}
        >
          <Select
            mode={"multiple"}
            allowClear
            placeholder={"Properties"}
            options={RECIPE_PROPERTY_OPTIONS}
          />
        </Form.Item>
      </Flex>

      <SectionHeader title={"Steps"} />
      <StepsList />

      <SectionHeader title={"Else"} />
      <Flex vertical gap={tokens.gap.small}>
        <Form.Item
          name={RECIPE_CREATION_FORM_FIELDS.note}
          style={{ marginBottom: 0 }}
        >
          <Input.TextArea placeholder={"Notes"} />
        </Form.Item>
        <Form.Item
          name={RECIPE_CREATION_FORM_FIELDS.sourceUrl}
          style={{ marginBottom: 0 }}
        >
          <Input placeholder={"Source URL"} />
        </Form.Item>
      </Flex>

      <Button
        type="primary"
        htmlType="submit"
        block
        disabled={isUploading}
        style={{ marginTop: tokens.margin.large }}
      >
        Save recipe
      </Button>
    </Form>
  );
};
