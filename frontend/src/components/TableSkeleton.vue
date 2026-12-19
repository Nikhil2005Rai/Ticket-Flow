<script setup lang="ts">
import Skeleton from 'primevue/skeleton'
</script>

<template>
  <div role="status" aria-label="Loading rows" class="grid size-full content-start divide-y divide-border overflow-hidden bg-surface">
    <div v-for="row in 6" :key="row" class="grid grid-cols-[2fr_1fr_1fr] gap-8 px-5 py-4">
      <Skeleton :width="row % 2 ? '80%' : '65%'" />
      <Skeleton width="60%" />
      <Skeleton width="70%" />
    </div>
  </div>
</template>
