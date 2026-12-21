import { Empty, Flex, Grid, Spin } from "antd";
import { Children, type ReactNode, useEffect, useRef } from "react";

import { tokens } from "#/theme/tokens.ts";

type Breakpoint = "xs" | "sm" | "md" | "lg" | "xl";

/** Columns per antd breakpoint, like shopping pages: cards fill their column, so their size only resets at these breakpoints. */
const DEFAULT_COLUMNS: Record<Breakpoint, number> = {
  xs: 2,
  sm: 3,
  md: 3,
  lg: 4,
  xl: 5, // the page box stops growing at tokens.layout.maxWidth, so xxl needs no own count
};

/** Distance to the end of the grid at which the next page is loaded. */
const LOAD_MORE_MARGIN_PX = 200;

export type EndlessScrollGridProps = {
  children: ReactNode;
  emptyDescription: string;
  /** Overrides the columns per breakpoint. */
  columns?: Record<Breakpoint, number>;
  loading?: boolean;
  hasMore: boolean;
  onLoadMore: () => void;
};

// inspired by https://juntao.substack.com/p/react-code-interview-002-infinite
export const EndlessScrollGrid = ({
  children,
  emptyDescription,
  columns = DEFAULT_COLUMNS,
  loading,
  hasMore,
  onLoadMore,
}: EndlessScrollGridProps) => {
  const screens = Grid.useBreakpoint();
  const breakpoint: Breakpoint = screens.xl
    ? "xl"
    : screens.lg
      ? "lg"
      : screens.md
        ? "md"
        : screens.sm
          ? "sm"
          : "xs";
  const containerRef = useRef<HTMLDivElement>(null);
  const triggerRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!hasMore || loading || !triggerRef.current) return;

    const observerOptions = {
      root: containerRef.current,
      rootMargin: `${LOAD_MORE_MARGIN_PX}px`,
    };
    const observer = new IntersectionObserver(
      (entries) => entries[0].isIntersecting && onLoadMore(),
      observerOptions,
    );

    observer.observe(triggerRef.current);
    return () => observer.disconnect();
  }, [hasMore, loading, onLoadMore]);

  const isEmpty = Children.count(children) === 0 && !loading;

  return (
    <div
      ref={containerRef}
      style={{ flex: 1, minHeight: 0, overflowY: "auto" }}
    >
      {isEmpty ? (
        <Empty
          image={Empty.PRESENTED_IMAGE_SIMPLE}
          description={emptyDescription}
        />
      ) : (
        <div
          style={{
            display: "grid",
            gap: tokens.gap.medium,
            gridTemplateColumns: `repeat(${columns[breakpoint]}, minmax(0, 1fr))`,
            // Keeps the card shadows from being clipped by the scroll container
            padding: tokens.padding.xsmall,
          }}
        >
          {children}
        </div>
      )}

      <div ref={triggerRef} />

      {loading && (
        <Flex
          justify={"center"}
          style={{ paddingBlock: tokens.padding.medium }}
        >
          <Spin />
        </Flex>
      )}
    </div>
  );
};
