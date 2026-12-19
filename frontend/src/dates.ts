const date = new Intl.DateTimeFormat('en-IN', { day: 'numeric', month: 'short', year: 'numeric' })
const time = new Intl.DateTimeFormat('en-IN', { hour: 'numeric', minute: '2-digit', hour12: true })

export function formatDate(value: string) {
  return date.format(new Date(value))
}

export function formatDateTime(value: string) {
  return formatDate(value) + ', ' + time.format(new Date(value)).toLowerCase()
}
