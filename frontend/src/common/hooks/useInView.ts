import { useEffect, useRef, useState } from "react";

type InViewOptions = {
  /** Grows the viewport, e.g. "200px" to trigger before the element is visible. */
  rootMargin?: string;
  /** Stay `true` after the element was visible once. */
  once?: boolean;
};

/**
 * Tracks whether an element is visible in the viewport.
 * Clipping by scroll containers is respected, so it also works in horizontal scroll lists.
 *
 * @returns `[ref, inView]`: attach `ref` to the observed element.
 */
export const useInView = <T extends Element>({
  rootMargin,
  once = false,
}: InViewOptions = {}) => {
  const ref = useRef<T>(null);
  const [inView, setInView] = useState(false);

  useEffect(() => {
    const element = ref.current;
    if (!element) return;

    const observer = new IntersectionObserver(
      ([entry]) => {
        setInView(entry.isIntersecting);
        if (entry.isIntersecting && once) observer.disconnect();
      },
      { rootMargin },
    );
    observer.observe(element);
    return () => observer.disconnect();
  }, [rootMargin, once]);

  return [ref, inView] as const;
};
