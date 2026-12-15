import { useEffect } from "react";

/**
 * Keeps the screen from locking while the calling component is mounted, using the
 * Screen Wake Lock API. A no-op where the API is unsupported (e.g. Safari on iOS).
 * The OS releases the lock when the tab is backgrounded, so it is re-requested on
 * `visibilitychange`.
 */
export const useWakeLock = () => {
  useEffect(() => {
    if (!("wakeLock" in navigator)) return;

    let sentinel: WakeLockSentinel | undefined;
    let cancelled = false;

    const requestWakeLock = () => {
      navigator.wakeLock
        .request("screen")
        .then((lock) => {
          if (cancelled) {
            void lock.release();
            return;
          }
          sentinel = lock;
        })
        .catch(() => {
          // Best-effort only, e.g. rejected due to low battery.
        });
    };

    const handleVisibilityChange = () => {
      if (document.visibilityState === "visible") requestWakeLock();
    };

    requestWakeLock();
    document.addEventListener("visibilitychange", handleVisibilityChange);

    return () => {
      cancelled = true;
      document.removeEventListener("visibilitychange", handleVisibilityChange);
      void sentinel?.release();
    };
  }, []);
};
