<script setup lang="ts">
import { formatDateTime } from '@/dates'
import PageHeader from '@/components/PageHeader.vue'
import { onMounted, ref } from 'vue'
import Button from 'primevue/button'
import Message from 'primevue/message'
import Tag from 'primevue/tag'
import { checkHealth } from '@/api/health'

const status = ref<'checking' | 'ok' | 'error'>('checking')
const lastChecked = ref('')

async function refresh() {
  status.value = 'checking'
  try {
    status.value = (await checkHealth()) ? 'ok' : 'error'
  } catch {
    status.value = 'error'
  }
  lastChecked.value = formatDateTime(new Date().toISOString())
}

onMounted(refresh)
</script>

<template>
  <main class="min-h-screen bg-page p-6 text-sm text-text">
    <div class="mx-auto max-w-lg pt-12">
      <PageHeader title="TicketFlow" subtitle="Service status" />
      <section class="rounded-md border border-border bg-surface" aria-labelledby="health">
        <div class="flex items-center justify-between gap-4 p-5">
          <div>
            <h2 id="health" class="font-semibold">Backend health</h2>
            <p class="mt-1 text-muted-copy">GET /api/health</p>
          </div>
          <div role="status">
            <Tag v-if="status === 'ok'" severity="secondary" icon="pi pi-check-circle" value="OK" />
            <Tag v-else-if="status === 'checking'" severity="secondary" value="Checking…" />
            <Tag v-else severity="danger" value="Unavailable" />
          </div>
        </div>
        <Message v-if="status === 'error'" severity="error" class="mx-5 mb-5">
          Health check failed. Check that the backend is running and try again.
        </Message>
        <div class="flex flex-wrap items-center justify-between gap-3 border-t border-border px-5 py-3">
          <span class="text-muted-copy">{{ lastChecked ? 'Last checked at ' + lastChecked : '' }}</span>
          <Button
            label="Check again"
            icon="pi pi-refresh"
            :loading="status === 'checking'"
            :disabled="status === 'checking'"
            @click="refresh"
          />
        </div>
      </section>
    </div>
  </main>
</template>
