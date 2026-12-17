<script setup lang="ts">
import { computed } from 'vue'
import { useData } from 'vitepress'

const { page } = useData()
const origin = import.meta.env.DEV ? 'http://localhost:5174' : ''
const destination = computed(() => {
  // 只有公共管理功能的技术与业务文章一一对应。
  const path = page.value.relativePath
  const article = /^admin\/[^/]+\/sys-[\w-]+\.md$/.test(path) ? path.slice(0, -3) : ''
  return origin + '/business/' + article
})
</script>

<template>
  <a class="document-switch" :href="destination" target="_self">业务文档 ↗</a>
</template>
