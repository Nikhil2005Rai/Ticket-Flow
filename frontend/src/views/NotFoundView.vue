<script setup lang="ts">
import { RouterLink } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
</script>

<template>
  <main class="grid min-h-screen place-items-center bg-page p-6 text-center text-sm text-text">
    <div>
      <p class="text-5xl font-semibold tracking-tight text-accent">404</p>
      <h1 class="mt-3 text-xl font-semibold">Page not found</h1>
      <p class="mt-2 text-muted-copy">This link may be outdated or the address may be incorrect.</p>
      <RouterLink :to="auth.user ? '/workspaces' : '/login'"
        class="mt-5 inline-flex items-center gap-2 font-medium text-accent hover:underline">
        <i class="pi pi-arrow-left text-xs" aria-hidden="true"></i>
        {{ auth.user ? 'Back to workspaces' : 'Go to login' }}
      </RouterLink>
    </div>
  </main>
</template>
