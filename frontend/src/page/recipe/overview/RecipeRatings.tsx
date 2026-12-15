import {
  DeleteOutlined,
  EditOutlined,
  MoreOutlined,
  PlusOutlined,
  UserOutlined,
} from "@ant-design/icons";
import {
  App,
  Avatar,
  Button,
  Dropdown,
  Empty,
  Flex,
  Input,
  Modal,
  Rate,
  Tag,
  Typography,
} from "antd";
import { type ReactNode, useState } from "react";
import { useTranslation } from "react-i18next";

import { TitleDivider } from "#/common/components/SectionHeader.tsx";
import type { RecipeRatingUiDTO } from "#/generated/interface-api.ts";
import { tokens } from "#/theme/tokens.ts";

import type { RecipeRatingsState } from "./hooks/useRecipeRatings.ts";

export const RATINGS_SECTION_ID = "recipe-ratings";

type OwnRatingModalProps = {
  open: boolean;
  ratings: RecipeRatingsState;
  onClose: () => void;
};

/** Creates or edits the own rating. */
const OwnRatingModal = ({ open, ratings, onClose }: OwnRatingModalProps) => {
  const { t } = useTranslation(["recipeOverview", "common"]);
  const { ownRating } = ratings;
  const [rating, setRating] = useState(ownRating?.rating ?? 0);
  const [comment, setComment] = useState(ownRating?.comment ?? "");

  const save = () =>
    ratings.save(rating, comment).then((saved) => saved && onClose());

  return (
    <Modal
      open={open}
      title={ownRating ? t("ratings.edit") : t("ratings.add")}
      onCancel={onClose}
      footer={
        <Flex justify="end" gap={tokens.gap.small}>
          <Button onClick={onClose}>{t("common:buttons.cancel")}</Button>
          <Button
            type="primary"
            loading={ratings.saving}
            disabled={rating === 0}
            onClick={save}
          >
            {t("common:buttons.save")}
          </Button>
        </Flex>
      }
    >
      <Flex vertical gap={tokens.gap.small}>
        <Rate value={rating} onChange={setRating} />
        <Input.TextArea
          value={comment}
          onChange={(event) => setComment(event.target.value)}
          placeholder={t("ratings.commentPlaceholder")}
          autoSize={{ minRows: 3 }}
        />
      </Flex>
    </Modal>
  );
};

type RatingItemProps = {
  rating: RecipeRatingUiDTO;
  own?: boolean;
  /** Shown after the date, e.g. a menu for the own rating. */
  actions?: ReactNode;
};

const RatingItem = ({ rating, own = false, actions }: RatingItemProps) => {
  const { t, i18n } = useTranslation("recipeOverview");

  return (
    <Flex vertical gap={tokens.gap.small}>
      <Flex align="center" gap={tokens.gap.small}>
        {/* placeholder for a later profile picture */}
        <Avatar size="small" icon={<UserOutlined />} />
        <Typography.Text strong>
          {rating.username ?? t("ratings.unknownUser")}
        </Typography.Text>
        {own && (
          <Tag color="blue" style={{ margin: 0 }}>
            {t("ratings.you")}
          </Tag>
        )}
        <Typography.Text type="secondary">
          {new Date(rating.date).toLocaleDateString(i18n.language)}
        </Typography.Text>
        {actions}
      </Flex>
      <Flex vertical gap={tokens.gap.xsmall}>
        <Rate disabled size="small" value={rating.rating} />
        {rating.comment && (
          <Typography.Paragraph style={{ margin: 0, whiteSpace: "pre-line" }}>
            {rating.comment}
          </Typography.Paragraph>
        )}
      </Flex>
    </Flex>
  );
};

type RecipeRatingsProps = {
  ratings: RecipeRatingsState;
};

/** Ratings section: the own rating first, then the ratings of the other users. */
export const RecipeRatings = ({ ratings }: RecipeRatingsProps) => {
  const { t } = useTranslation(["recipeOverview", "common"]);
  const { modal } = App.useApp();
  const [modalOpen, setModalOpen] = useState(false);
  const { ownRating } = ratings;

  const confirmDelete = () =>
    modal.confirm({
      title: t("ratings.deleteConfirm"),
      okText: t("common:buttons.delete"),
      okButtonProps: { danger: true },
      cancelText: t("common:buttons.cancel"),
      onOk: ratings.remove,
    });

  const ownRatingMenu = (
    <Dropdown
      trigger={["click"]}
      placement="bottomRight"
      menu={{
        items: [
          {
            key: "edit",
            icon: <EditOutlined />,
            label: t("common:buttons.edit"),
            onClick: () => setModalOpen(true),
          },
          {
            key: "delete",
            icon: <DeleteOutlined />,
            label: t("common:buttons.delete"),
            danger: true,
            onClick: confirmDelete,
          },
        ],
      }}
    >
      <Button
        size="small"
        icon={<MoreOutlined />}
        aria-label={t("ratings.actions")}
      />
    </Dropdown>
  );

  return (
    <Flex vertical gap={tokens.gap.medium} id={RATINGS_SECTION_ID}>
      <TitleDivider
        title={t("sections.ratings")}
        extra={
          !ownRating && (
            <Button
              size="small"
              icon={<PlusOutlined />}
              onClick={() => setModalOpen(true)}
            >
              {t("ratings.addShort")}
            </Button>
          )
        }
      />

      {ratings.totalCount === 0 && !ratings.loading && (
        <Empty
          image={Empty.PRESENTED_IMAGE_SIMPLE}
          description={t("ratings.empty")}
        />
      )}

      {ownRating && (
        <RatingItem rating={ownRating} own actions={ownRatingMenu} />
      )}

      {ratings.otherRatings.map((rating, index) => (
        <RatingItem key={rating.username ?? index} rating={rating} />
      ))}

      {ratings.hasMore && (
        <Flex justify="center">
          <Button loading={ratings.loading} onClick={ratings.loadMore}>
            {t("ratings.loadMore")}
          </Button>
        </Flex>
      )}

      {modalOpen && (
        <OwnRatingModal
          open={modalOpen}
          ratings={ratings}
          onClose={() => setModalOpen(false)}
        />
      )}
    </Flex>
  );
};
