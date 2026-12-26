import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { useRoute, useRouter, type LocationQueryRaw } from 'vue-router'
import type { Priority, SortField, Status, TicketQuery } from '@/types/ticket'
import { priorities, statuses } from '@/statusUi'

const sortFields: SortField[] = ['createdAt', 'priority', 'status', 'dueAt', 'updatedAt', 'title']

function sortField(value: unknown) {
  return sortFields.find(field => field === value)
}

function overdueValue(value: string | undefined) {
  if (value === 'true') return true
  if (value === 'false') return false
  return undefined
}

export function useTicketFilters() {
  const route = useRoute()
  const router= useRouter()

  function values(key: string) {
    const raw = route.query[key]
    const entries = Array.isArray(raw) ? raw : [raw]
    return entries.filter((entry): entry is string => !!entry)
  }

  function first(key: string){
    return values(key)[0]
  }

  function dateValue(key: string) {
    const value= first(key)
    if (value && Number.isFinite(Date.parse(value))) return value
  }

  const filters = computed<TicketQuery>(() => {
    let page = Number(first('page'))
    let size = Number(first('size'))
    if(!Number.isSafeInteger(page) || page < 1) page = 0
    if (!Number.isInteger(size) || size < 1 || size > 100) size = 20

    return {
      q: first('q'),
      status: values('status').filter((value): value is Status => Object.hasOwn(statuses, value)),
      priority: values('priority').filter((value): value is Priority => Object.hasOwn(priorities, value)),
      categoryId: values('categoryId').map(Number).filter(id => Number.isSafeInteger(id) && id > 0),
      overdue: overdueValue(first('overdue')),
      createdFrom: dateValue('createdFrom'),
      createdTo: dateValue('createdTo'),
      sort: sortField(first('sort')) ?? 'createdAt',
      dir: first('dir') === 'asc' ? 'asc' : 'desc',
      page,
      size,
    }
  })

  function change(params: LocationQueryRaw) {
    void router.replace({ query: { ...route.query, page: undefined, ...params } })
  }

  const search = ref(filters.value.q ?? '')
  let timer: ReturnType<typeof setTimeout> | undefined

  watch(() => filters.value.q, (q) => {
    clearTimeout(timer)
    search.value = q ?? ''
  })

  function searchFor(value: string | undefined) {
    search.value =  value ?? ''
    clearTimeout(timer)
    timer = setTimeout(() => change({ q: search.value.trim() || undefined }), 300)
  }

  onBeforeUnmount(() => clearTimeout(timer))

  function reset() {
    clearTimeout(timer)
    search.value = ''
    void router.replace({ query: {} })
  }

  function sortBy(field: unknown, order: number | null | undefined) {
    const sort = sortField(field)
    if(sort) change({ sort, dir: order === 1 ? 'asc' : 'desc' })
  }

  // 25 tak ke tickets chahiye toh API ko 26 ki midnight bhejte hain
  const fromDate = computed(() => filters.value.createdFrom ? new Date(filters.value.createdFrom) : null)
  const throughDate = computed(() => filters.value.createdTo ? new Date(Date.parse(filters.value.createdTo) - 1) : null)

  function setDate(key: 'createdFrom' | 'createdTo', value: unknown) {
    if(!(value instanceof Date)) {
      change({ [key]: undefined })
      return
    }
    const seletedDate= new Date(value)
    seletedDate.setHours(0, 0, 0, 0)
    if (key === 'createdTo') seletedDate.setDate(seletedDate.getDate() + 1)

    change({ [key]: seletedDate.toISOString() })
  }

  return { filters, change, search, searchFor, reset, sortBy, fromDate, throughDate, setDate }
}
