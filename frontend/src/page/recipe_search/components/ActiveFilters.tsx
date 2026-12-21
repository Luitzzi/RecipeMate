import { FolderOutlined } from "@ant-design/icons";
import { Flex, Tag } from "antd";

import type { ActiveFilter } from "#/page/recipe_search/utils/activeFilters.ts";
import { tokens } from "#/theme/tokens.ts";

export type ActiveFiltersProps = {
  filters: ActiveFilter[];
  /** Label of the folder filter, if the search is limited to a folder */
  folderLabel?: string;
  onRemoveFolder: () => void;
  onRemove: (filter: ActiveFilter) => void;
};

/** The selected filter options as tags. Closing a tag removes the filter. */
export const ActiveFilters = ({
  filters,
  folderLabel,
  onRemoveFolder,
  onRemove,
}: ActiveFiltersProps) => {
  if (!folderLabel && filters.length === 0) return null;

  return (
    <Flex
      wrap
      gap={tokens.gap.small}
      style={{ marginTop: tokens.margin.medium }}
    >
      {folderLabel && (
        <Tag
          icon={<FolderOutlined />}
          color={"processing"}
          closable
          onClose={(event) => {
            // The tag disappears, because the filter is removed from the state
            event.preventDefault();
            onRemoveFolder();
          }}
        >
          {folderLabel}
        </Tag>
      )}
      {filters.map((filter) => (
        <Tag
          key={filter.key}
          closable={filter.remove !== undefined}
          onClose={(event) => {
            event.preventDefault();
            onRemove(filter);
          }}
        >
          {filter.label}
        </Tag>
      ))}
    </Flex>
  );
};
