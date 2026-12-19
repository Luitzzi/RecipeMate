export type SaveQueue<T> = {
  /** Last value known to be stored on the server. */
  confirmed: T;
  /** Value of the latest edit. */
  latest: T;
  saving: boolean;
};

/**
 * Saves the latest value, one request at a time. Values set on `queue.latest` in the meantime are
 * saved afterwards. As each value replaces the previous one, only the newest has to be sent.
 *
 * A failed save only counts if there is no newer edit, as that one includes the failed change.
 *
 * @returns Whether the latest value was saved. If not, it is reset to the confirmed value.
 */
export const saveLatest = async <T>(
  queue: SaveQueue<T>,
  save: (value: T) => Promise<unknown>,
): Promise<boolean> => {
  queue.saving = true;
  for (;;) {
    const sent = queue.latest;
    let saved = true;
    try {
      await save(sent);
      queue.confirmed = sent;
    } catch {
      saved = false;
    }

    if (queue.latest === sent) {
      queue.latest = queue.confirmed;
      queue.saving = false;
      return saved;
    }
  }
};
