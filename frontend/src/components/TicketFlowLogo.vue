<script setup lang="ts">
import { useTheme } from '@/composables/useTheme'

const { isDark } = useTheme()
</script>

<template>
  <picture class="shrink-0">
    <source type="image/svg+xml" :srcset="isDark ? '/ticketflow-dark.svg' : '/ticketflow-light.svg'" />
    <img :src="isDark ? '/ticketflow-dark.png' : '/ticketflow-light.png'" alt="" width="28" height="28" />
  </picture>
</template>
