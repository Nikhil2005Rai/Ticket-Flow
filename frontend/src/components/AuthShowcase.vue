<script setup lang="ts">
import { useTheme } from '@/composables/useTheme'
import ticketsLight from '@/assets/showcase/tickets-light.webp'
import ticketsDark from '@/assets/showcase/tickets-dark.webp'
import detailLight from '@/assets/showcase/detail-light.webp'
import detailDark from '@/assets/showcase/detail-dark.webp'

const { isDark } = useTheme()
</script>

<template>
  <div class="showcase mt-8" aria-hidden="true">
    <img
      :src="isDark ? ticketsDark : ticketsLight"
      alt="" loading="lazy" width="2314" height="910"
      class="w-[86%] rounded-md border border-surface bg-surface"
    />
    <img
      :src="isDark ? detailDark : detailLight"
      alt="" loading="lazy" width="2314" height="968"
      class="relative -mt-[7%] ml-auto w-[95%] rounded-md border border-surface bg-surface shadow-sm"
    />
  </div>
</template>

<style scoped>
@media (prefers-reduced-motion: no-preference) {
  .showcase {
    animation: reveal 300ms ease-out;
  }
}

@keyframes reveal {
  from {
    opacity: 0;
    transform: translateY(8px);
  }
}
</style>
