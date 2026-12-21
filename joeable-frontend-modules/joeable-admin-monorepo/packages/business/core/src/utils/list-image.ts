// 只共享并发额度，不在页面或账号之间缓存图片。
const pending = new Set<() => void>();
let active = 0;

export async function loadListImage(
  load: (signal: AbortSignal) => Promise<Blob>,
  signal: AbortSignal,
  allowJpeg = false,
) {
  if (signal.aborted) return undefined;
  if (active < 4) {
    active++;
  } else {
    const ready = await new Promise<boolean>((resolve) => {
      function resume() {
        pending.delete(resume);
        signal.removeEventListener('abort', cancel);
        resolve(true);
      }
      function cancel() {
        pending.delete(resume);
        resolve(false);
      }
      pending.add(resume);
      signal.addEventListener('abort', cancel, { once: true });
    });
    if (!ready) return undefined;
  }
  try {
    if (signal.aborted) return undefined;
    const image = await load(signal);
    if (
      !signal.aborted &&
      (image.type === 'image/png' ||
        (allowJpeg && image.type === 'image/jpeg')) &&
      image.size > 0
    ) {
      return URL.createObjectURL(image);
    }
    return undefined;
  } finally {
    // 先把当前名额交给队首，防止新请求和被唤醒的请求占用同一名额。
    const next = pending.values().next().value;
    if (next) next();
    else active--;
  }
}
