import { type RefObject, useEffect } from "react";

/** Whether an element between target and boundary can scroll vertically. */
const isInsideScrollable = (target: EventTarget | null, boundary: Element) => {
  for (
    let el = target instanceof Element ? target : null;
    el && el !== boundary;
    el = el.parentElement
  ) {
    const { overflowY } = getComputedStyle(el);
    if (
      (overflowY === "auto" || overflowY === "scroll") &&
      el.scrollHeight > el.clientHeight
    )
      return true;
  }
  return false;
};

/**
 * Keeps wheel scrolling inside the referenced element from reaching the page behind it.
 * Wheel events that no scrollable child can consume are cancelled.
 * Scrollable children must contain their own overscroll via `overscrollBehavior: "contain"`.
 *
 * Use-case: Floating, non-modal panels such as popovers.
 */
export const useContainWheelScroll = (ref: RefObject<HTMLElement | null>) => {
  useEffect(() => {
    const container = ref.current;
    if (!container) return;
    const handleWheel = (e: WheelEvent) => {
      if (!isInsideScrollable(e.target, container)) e.preventDefault();
    };
    container.addEventListener("wheel", handleWheel, { passive: false });
    return () => container.removeEventListener("wheel", handleWheel);
  }, [ref]);
};
