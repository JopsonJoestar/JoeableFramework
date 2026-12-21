<script lang="ts" setup>
import { AuthPageLayout } from '@vben/layouts';
import { preferences, usePreferences } from '@vben/preferences';

import { useApplication } from '../index';
import { $t } from '../locales';

const { login } = useApplication();
const { authPanelCenter, isDark } = usePreferences();
</script>

<template>
  <AuthPageLayout
    class="joeable-auth relative"
    :class="{ 'auth-split': !authPanelCenter }"
    :copyright="false"
    :app-name="$t(login.title)"
    :slogan-image="login.image"
    :page-description="$t(login.description)"
    :page-title="$t(login.title)"
  >
    <template #logo>
      <div
        class="absolute start-4 top-4 z-10 flex h-10 max-w-[60%] items-center gap-3 sm:start-7 sm:top-6"
      >
        <img
          alt=""
          class="size-9 shrink-0 sm:size-10"
          :src="isDark ? preferences.logo.sourceDark : preferences.logo.source"
        />
        <span class="truncate text-base font-semibold tracking-wide sm:text-lg">
          {{ preferences.app.name }}
        </span>
      </div>
    </template>
  </AuthPageLayout>
</template>

<style scoped>
/* 仅修饰分栏插画区，居中模式保留 Vben 的背景和面板。 */
.joeable-auth.auth-split :deep(.login-background) {
  background:
    radial-gradient(ellipse at 46% 42%, #fff 0%, transparent 58%),
    linear-gradient(145deg, #f3f8ff, #dfeeff 58%, #e9f9ff);
  filter: none;
}

.joeable-auth.auth-split.dark :deep(.login-background) {
  background:
    radial-gradient(ellipse at 48% 48%, #154978, transparent 64%),
    linear-gradient(145deg, #0b162b, #102744 58%, #0b182c);
}

.joeable-auth.auth-split :deep(.login-background)::after {
  position: absolute;
  inset: 0;
  content: '';
  background-image:
    repeating-linear-gradient(30deg, #398dec17 0 1px, transparent 1px 36px),
    repeating-linear-gradient(150deg, #398dec17 0 1px, transparent 1px 36px);
  mask-image: radial-gradient(ellipse at 50% 55%, black, transparent 72%);
}

.joeable-auth :deep(.login-background + .flex-col-center) {
  margin-inline-end: 0;
  text-align: center;
}

.joeable-auth :deep(.animate-float) {
  width: min(85%, 85vh, 54rem);
  height: auto;
  max-height: 56vh;
  object-fit: contain;
  filter: drop-shadow(0 20px 24px rgb(16 87 174 / 14%));
}

.joeable-auth :deep(.animate-float + div) {
  margin-top: 2rem;
  font-size: clamp(1.5rem, 1.6vw, 2rem);
  font-weight: 650;
  line-height: 1.4;
  letter-spacing: 0.02em;
}

.joeable-auth :deep(.animate-float + div + div) {
  margin-top: 0.75rem;
  font-size: 1rem;
  letter-spacing: 0.06em;
  color: #526884;
}

.joeable-auth.dark :deep(.animate-float + div + div) {
  color: #b4cce6;
}

@media (prefers-reduced-motion: reduce) {
  .joeable-auth :deep(.animate-float) {
    animation: none;
  }
}
</style>
