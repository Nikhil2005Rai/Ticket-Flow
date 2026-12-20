<script setup lang="ts">
import type { Category } from '@/api/categories'

defineProps<{ category: Pick<Category, 'name' | 'color'> }>()
</script>

<template>
  <span class="inline-flex max-w-full items-center gap-2">
    <span class="size-2 shrink-0 rounded-full" :style="{ backgroundColor: category.color }" aria-hidden="true"></span>
    <span class="wrap-anywhere">{{ category.name }}</span>
  </span>
</template>
