import { Button, Dropdown, type MenuProps } from "antd";
import type { ReactNode } from "react";

export type CardAction = {
  key?: string;
  icon: ReactNode;
  ariaLabel?: string;
  onClick?: () => void;
  // If set, the action opens a dropdown menu with these items
  menu?: MenuProps["items"];
};

type Props = {
  action: CardAction;
  onMouseEnter?: () => void;
  onMouseLeave?: () => void;
};

/** Round icon button for the corner of a card. Never triggers the click of the card. */
export const CardActionButton = ({
  action,
  onMouseEnter,
  onMouseLeave,
}: Props) => {
  const button = (
    <Button
      icon={action.icon}
      aria-label={action.ariaLabel}
      onClick={(e) => {
        e.stopPropagation();
        action.onClick?.();
      }}
      shape="circle"
      onMouseEnter={onMouseEnter}
      onMouseLeave={onMouseLeave}
    />
  );

  return action.menu ? (
    <Dropdown
      trigger={["click"]}
      placement={"bottomRight"}
      menu={{
        items: action.menu,
        // Prevent menu clicks from bubbling to the card through the portal
        onClick: ({ domEvent }) => domEvent.stopPropagation(),
      }}
    >
      {button}
    </Dropdown>
  ) : (
    button
  );
};
