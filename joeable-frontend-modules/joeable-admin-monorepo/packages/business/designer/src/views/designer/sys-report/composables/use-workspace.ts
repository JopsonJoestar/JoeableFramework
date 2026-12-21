import type { Ref } from 'vue';

import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';

type Side = 'data' | 'inspector';
const limits = { data: [200, 360], inspector: [260, 420] } as const;
const sizes: readonly number[] = [50, 75, 100, 125, 150, 200];
export function useWorkspace(
  root: Ref<HTMLElement | undefined>,
  userId?: string,
) {
  const key = userId ? `joeable:admin:report-layout:${userId}` : undefined;
  const width = ref(window.innerWidth);
  const zoom = ref<number>(100);
  const left = ref(240);
  const right = ref(300);
  const preferred = ref<Side>('inspector');
  const data = ref<boolean>();
  const inspector = ref<boolean>();
  function setWidth(side: Side, next: number) {
    const [min, max] = limits[side];
    const value = Math.min(max, Math.max(min, Math.round(next)));
    if (side === 'data') left.value = value;
    else right.value = value;
    preferred.value = side;
  }
  if (key) {
    try {
      const value = JSON.parse(localStorage.getItem(key) ?? 'null');
      if (Number.isFinite(value?.left)) setWidth('data', value.left);
      if (Number.isFinite(value?.right)) setWidth('inspector', value.right);
      if (typeof value?.data === 'boolean') data.value = value.data;
      if (typeof value?.inspector === 'boolean')
        inspector.value = value.inspector;
      preferred.value = value?.preferred === 'data' ? 'data' : 'inspector';
    } catch {
      /* 浏览器禁用存储时使用内存偏好。 */
    }
    watch([left, right, data, inspector, preferred], () => {
      try {
        localStorage.setItem(
          key,
          JSON.stringify({
            left: left.value,
            right: right.value,
            data: data.value,
            inspector: inspector.value,
            preferred: preferred.value,
          }),
        );
      } catch {
        /* 仅本次会话生效。 */
      }
    });
  }
  const showLeft = computed(() => data.value ?? width.value >= 1400);
  const showRight = computed(() => inspector.value ?? true);
  const compact = computed(
    () =>
      width.value < 1200 || width.value - left.value - right.value - 46 < 760,
  );
  const dataOpen = computed({
    get: () =>
      showLeft.value &&
      (!compact.value || !showRight.value || preferred.value === 'data'),
    set: (open: boolean) => {
      data.value = open;
      if (open) preferred.value = 'data';
    },
  });
  const inspectorOpen = computed({
    get: () =>
      showRight.value &&
      (!compact.value || !showLeft.value || preferred.value === 'inspector'),
    set: (open: boolean) => {
      inspector.value = open;
      if (open) preferred.value = 'inspector';
    },
  });
  function startResize(e: PointerEvent, side: Side) {
    const el = e.currentTarget as HTMLElement;
    el.setPointerCapture(e.pointerId);
    const initial = side === 'data' ? left.value : right.value;
    const move = (event: PointerEvent) =>
      setWidth(
        side,
        initial + (event.clientX - e.clientX) * (side === 'data' ? 1 : -1),
      );
    el.addEventListener('pointermove', move);
    el.addEventListener(
      'lostpointercapture',
      () => el.removeEventListener('pointermove', move),
      { once: true },
    );
  }
  function changeZoom(direction: number) {
    zoom.value = sizes[sizes.indexOf(zoom.value) + direction] ?? zoom.value;
  }
  function resetLayout() {
    left.value = 240;
    right.value = 300;
    preferred.value = 'inspector';
    data.value = undefined;
    inspector.value = undefined;
    zoom.value = 100;
  }
  let observer: ResizeObserver | undefined;
  onMounted(() => {
    if (!root.value) return;
    observer = new ResizeObserver(([entry]) => {
      if (entry?.contentRect.width) width.value = entry.contentRect.width;
    });
    observer.observe(root.value);
  });
  onBeforeUnmount(() => observer?.disconnect());
  return {
    compact,
    left,
    right,
    zoom,
    changeZoom,
    resetLayout,
    startResize,
    setWidth,
    dataOpen,
    inspectorOpen,
  };
}
