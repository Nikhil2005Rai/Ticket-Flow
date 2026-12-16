<script setup lang="ts">
import { RouterView, useRoute } from 'vue-router'
import Button from 'primevue/button'
import Message from 'primevue/message'
import ProgressSpinner from 'primevue/progressspinner'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const route = useRoute()
function retry() {
  window.location.reload()
}
</script>

<template>
  <RouterView v-if="auth.ready || route.path === '/health'" :key="String(route.params.slug ?? route.path)" />
  <main v-else class="grid min-h-screen place-items-center bg-page p-6 text-sm">
    <div v-if="auth.startupError" class="grid justify-items-center gap-4">
      <Message severity="error">{{ auth.startupError }}</Message>
      <Button label="Try again" @click="retry" />
    </div>
    <ProgressSpinner v-else class="size-8" aria-label="Checking your session" />
  </main>
</template>

