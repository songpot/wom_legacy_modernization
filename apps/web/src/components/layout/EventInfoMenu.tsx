"use client";

import { Menu } from "antd";
import type { MenuProps } from "antd";
import { usePathname, useRouter } from "next/navigation";
import { useMemo } from "react";

import { MAIN_NAV_GROUPS } from "./nav-config";

/** Horizontal top navigation: Event Info / Base Info / Security. */
export function EventInfoMenu() {
  const router = useRouter();
  const pathname = usePathname();

  const items = useMemo<MenuProps["items"]>(
    () =>
      MAIN_NAV_GROUPS.map((group) => ({
        key: group.key,
        label: group.label,
        popupClassName: "wom-nav-popup",
        children: group.children.map((leaf) => ({
          key: leaf.key,
          label: leaf.label,
        })),
      })),
    [],
  );

  return (
    <Menu
      className="wom-main-nav"
      data-testid="main-navigation"
      items={items}
      mode="horizontal"
      onClick={({ key }) => router.push(key)}
      selectedKeys={[pathname]}
      theme="dark"
    />
  );
}
