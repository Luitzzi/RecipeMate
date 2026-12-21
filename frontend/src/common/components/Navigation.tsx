import { Flex, Menu } from "antd";
import type { LucideIcon } from "lucide-react";
import {
  Calendar,
  Home,
  List,
  ShieldCheck,
  ShoppingCart,
  User,
} from "lucide-react";
import { useTranslation } from "react-i18next";
import { Link, useLocation, useNavigate } from "react-router";

import { useCurrentAccount } from "#/common/account/currentAccountContext.ts";
import { tokens } from "#/theme/tokens.ts";

type NavItem = { key: string; icon: LucideIcon; label: string };

const NAV_ITEMS: NavItem[] = [
  { key: "/shopping-list", icon: ShoppingCart, label: "Shopping List" },
  { key: "/meal-prepping", icon: Calendar, label: "Meal Prepping" },
  { key: "/", icon: Home, label: "Feed" },
  { key: "/my-recipes", icon: List, label: "Meine Rezepte" },
  { key: "/profile", icon: User, label: "Profile" },
];

const selectedKeyFor = (items: NavItem[], pathname: string) =>
  items.find(({ key }) =>
    key === "/" ? pathname === "/" : pathname.startsWith(key),
  )?.key ?? pathname;

const toMenuItems = (items: NavItem[]) =>
  items.map(({ key, icon: Icon, label }) => ({
    key,
    icon: <Icon size={tokens.iconSize.medium} />,
    label,
  }));

const MobileTabBar = ({
  items,
  selectedKey,
}: {
  items: NavItem[];
  selectedKey: string;
}) => (
  <Flex
    component="nav"
    style={{
      position: "sticky",
      bottom: 0,
      background: tokens.color.background.container,
      borderTop: `${tokens.borderWidth}px solid ${tokens.color.border.subtle}`,
    }}
  >
    {items.map(({ key, icon: Icon, label }) => {
      const active = key === selectedKey;
      return (
        <Link
          key={key}
          to={key}
          aria-label={label}
          aria-current={active ? "page" : undefined}
          style={{
            flex: 1,
            height: tokens.layout.tabBarHeight,
            display: "flex",
            flexDirection: "column",
            alignItems: "center",
            justifyContent: "center",
            gap: tokens.gap.small,
            color: active ? tokens.color.primary : tokens.color.text.secondary,
            fontWeight: active
              ? tokens.fontWeight.strong
              : tokens.fontWeight.regular,
            textDecoration: "none",
            overflow: "hidden",
          }}
        >
          <Icon size={tokens.iconSize.large} />
        </Link>
      );
    })}
  </Flex>
);

type NavigationProps = {
  /** Horizontal menu on framed (desktop) layouts, sticky tab bar otherwise. */
  framed: boolean;
};

export const Navigation = ({ framed }: NavigationProps) => {
  const { pathname } = useLocation();
  const navigate = useNavigate();
  const { t } = useTranslation("admin");
  const { account } = useCurrentAccount();

  // Admins get an extra entry for the user overview
  const items: NavItem[] = account?.admin
    ? [...NAV_ITEMS, { key: "/admin", icon: ShieldCheck, label: t("nav") }]
    : NAV_ITEMS;
  const selectedKey = selectedKeyFor(items, pathname);

  if (framed) {
    return (
      <Menu
        mode="horizontal"
        items={toMenuItems(items)}
        selectedKeys={[selectedKey]}
        onClick={({ key }) => navigate(key)}
      />
    );
  }

  return <MobileTabBar items={items} selectedKey={selectedKey} />;
};
