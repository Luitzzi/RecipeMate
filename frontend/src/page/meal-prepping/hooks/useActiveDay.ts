import { useCallback, useEffect, useRef, useState } from "react";

/** A day counts as reached this many px before it touches the header. */
const TOLERANCE = 24;

/**
 * Tracks which day of the agenda is at the top of the page, below the sticky header.
 *
 * @param initialIndex Active day until the user scrolls
 * @returns `headerRef` for the sticky header, `dayRef(index)` for each day element.
 */
export const useActiveDay = (initialIndex: number) => {
  const headerRef = useRef<HTMLDivElement>(null);
  const dayElements = useRef(new Map<number, HTMLElement>());
  const [activeIndex, setActiveIndex] = useState(initialIndex);
  const [headerHeight, setHeaderHeight] = useState(0);

  const dayRef = useCallback(
    (index: number) => (element: HTMLElement | null) => {
      if (element) dayElements.current.set(index, element);
      else dayElements.current.delete(index);
    },
    [],
  );

  const scrollToDay = useCallback(
    (index: number, behavior: ScrollBehavior = "smooth") => {
      const element = dayElements.current.get(index);
      if (!element) return;
      const headerOffset = headerRef.current?.offsetHeight ?? 0;
      window.scrollTo({
        top:
          element.getBoundingClientRect().top + window.scrollY - headerOffset,
        behavior,
      });
    },
    [],
  );

  useEffect(() => {
    const header = headerRef.current;
    if (!header) return;
    const observer = new ResizeObserver(() =>
      setHeaderHeight(header.offsetHeight),
    );
    observer.observe(header);
    return () => observer.disconnect();
  }, []);

  useEffect(() => {
    const onScroll = () => {
      // Nothing rendered yet: keep the initial day
      if (!headerRef.current || dayElements.current.size === 0) return;

      const line = headerRef.current.getBoundingClientRect().bottom + TOLERANCE;
      let active = 0;
      dayElements.current.forEach((element, index) => {
        if (element.getBoundingClientRect().top <= line)
          active = Math.max(active, index);
      });
      setActiveIndex(active);
    };
    window.addEventListener("scroll", onScroll, { passive: true });
    return () => window.removeEventListener("scroll", onScroll);
  }, []);

  return { headerRef, dayRef, headerHeight, activeIndex, scrollToDay };
};
