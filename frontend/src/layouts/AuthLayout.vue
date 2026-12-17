<script setup lang="ts">
import ThemeToggle from '@/components/ThemeToggle.vue'

const features = [
  'Assign tickets to available agents',
  'Keep one active ticket per agent',
  'Follow the full activity history',
]
</script>

<template>
  <main class="grid min-h-screen bg-page text-sm text-text lg:grid-cols-2">
    <aside class="hidden place-items-center bg-sidebar p-12 text-nav lg:grid dark:border-r dark:border-border">
      <div class="w-full max-w-sm">
        <div class="flex items-center gap-3 text-xl font-semibold text-nav-title">
          <span class="inline-grid size-6 shrink-0 place-items-center rounded-md bg-mark text-mark-icon"><i class="pi pi-ticket text-sm" aria-hidden="true"></i></span> TicketFlow
        </div>
        <p class="mt-5 text-lg">A shared queue for your support team.</p>
        <ul class="mt-8 grid gap-4 border-t border-nav-active pt-8">
          <li v-for="feature in features" :key="feature" class="flex items-center gap-3">
            <i class="pi pi-check text-indicator dark:text-nav" aria-hidden="true"></i>{{ feature }}
          </li>
        </ul>
      </div>
    </aside>
    <div class="relative grid place-items-center px-6 py-20">
      <ThemeToggle class="absolute top-4 right-4" />
      <div class="w-full max-w-sm">
        <div class="mb-5 flex items-center justify-center gap-2 font-semibold lg:hidden">
          <span class="inline-grid size-6 shrink-0 place-items-center rounded-md bg-mark text-mark-icon"><i class="pi pi-ticket text-sm" aria-hidden="true"></i></span> TicketFlow
        </div>
        <section class="auth-card rounded-md border border-border bg-surface p-5">
          <slot />
        </section>
      </div>
    </div>
  </main>
</template>
