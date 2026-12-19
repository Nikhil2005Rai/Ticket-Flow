import { onUnmounted, ref } from 'vue'

export function useRelativeTime() {
  const now = ref(Date.now())
  const oneMinute = 60 * 1000
  const clock = window.setInterval(() => {
    now.value = Date.now()
  }, oneMinute)
  onUnmounted(() => window.clearInterval(clock))

  return (value: string) => {
    const elapsed = now.value - Date.parse(value)
    const minutes = Math.max(0, Math.floor(elapsed / oneMinute))
    if (!minutes) return 'Just now'
    if (minutes < 60) return minutes + 'm ago'

    if (minutes < 1440) {
      const hours = Math.floor(minutes/60)
      return hours + 'h ago'
    }
    const days = Math.floor(minutes / 1440)
    return days + 'd ago'
  }
}
