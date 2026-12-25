<script setup lang="ts">
import AuthShowcase from '@/components/AuthShowcase.vue'
import ThemeToggle from '@/components/ThemeToggle.vue'
import TicketFlowLogo from '@/components/TicketFlowLogo.vue'

defineProps<{ artwork?: boolean }>()
</script>

<template>
  <main class="grid min-h-screen bg-page text-sm text-text lg:grid-cols-2">
    <aside
      v-if="artwork" aria-hidden="true"
      class="hidden bg-sidebar bg-[url('/LoginPage.png')] bg-cover [background-position:55%_35%] lg:block dark:bg-[url('/LoginPage-dark.png')]"
    ></aside>
    <aside v-else class="hidden place-items-center bg-sidebar p-12 text-nav lg:grid dark:border-r dark:border-border">
      <div class="w-full max-w-[520px]">
        <div class="flex items-center gap-3 text-xl font-semibold text-nav-title">
          <TicketFlowLogo /> TicketFlow
        </div>
        <p class="mt-5 text-lg">A shared queue for your support team.</p>
        <AuthShowcase />
      </div>
    </aside>
    <div class="relative grid place-items-center px-6 py-20">
      <ThemeToggle class="absolute top-4 right-4" />
      <div class="w-full max-w-sm">
        <div class="mb-5 flex items-center justify-center gap-2 font-semibold"
          :class="artwork ? 'lg:absolute lg:top-5 lg:left-6 lg:text-base' : 'lg:hidden'">
          <TicketFlowLogo /> TicketFlow
        </div>
        <section class="auth-card rounded-md border border-border bg-surface p-5">
          <slot />
        </section>
      </div>
    </div>
  </main>
</template>
