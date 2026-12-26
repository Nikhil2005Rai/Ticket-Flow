import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '@/views/HomeView.vue'
import AuthView from '@/views/AuthView.vue'
import WorkspacesView from '@/views/WorkspacesView.vue'
import AppLayout from '@/layouts/AppLayout.vue'
import MembersView from '@/views/MembersView.vue'
import InvitationsView from '@/views/InvitationsView.vue'
import InviteView from '@/views/InviteView.vue'
import { handleUnauthorized } from '@/api/client'
import { useAuthStore } from '@/stores/auth'

const ticketsView = () => import('@/views/TicketsView.vue')

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    { 
      path: '/', 
      redirect: '/workspaces' },
    { 
      path: '/health',
      component: HomeView },
    { 
      path: '/login', 
      component: AuthView, 
      props: { 
        mode: 'login'
       } 
      },
    { 
      path: '/register', 
      component: AuthView, 
      props: { 
        mode: 'register' 
      } 
    },
    { 
      path: '/workspaces', 
      component: WorkspacesView, 
      meta: { 
        requiresAuth: true
       
      }
     },
    { 
      path: '/invite/:token', 
      component: InviteView, 
      props: true, meta: { 
        requiresAuth: true } },
    {
      path: '/w/:slug',
      component: AppLayout,
      props: true,
      meta: { requiresAuth: true },
      children: [
        { 
          path: '', 
          redirect: { 
            name: 'dashboard' } },
        {
          path: 'dashboard',
          name: 'dashboard',
          component: () => import('@/views/DashboardView.vue'),
        },
        { 
          path: 'settings', 
          component: () => import('@/views/SettingsView.vue')
         },
        { 
          path: 'tickets',
           component: ticketsView },
        { 
          path: 'queue', 
          name: 'queue', 
          component: ticketsView 
        },
        { path: 'my-tickets', name: 'my-tickets', component: ticketsView },
        {
          path: 'tickets/:id(\\d+)',
          name: 'ticket-detail',
          component: () => import('@/views/TicketDetailView.vue'),
        },
        { path: 'categories', component: () => import('@/views/CategoriesView.vue') },
        { path: 'members', component: MembersView },
        { path: 'invitations', component: InvitationsView },
      ],
    },
    { path: '/:pathMatch(.*)*', component: () => import('@/views/NotFoundView.vue') },
  ],
})

function loginPage(redirect: string) {

  return { 
    path: '/login', 
    
    query: { redirect } }
}

export function setupAuth() {
  const auth = useAuthStore()
  handleUnauthorized(() => {
    auth.user = null
    const current = router.currentRoute.value
    if (current.meta.requiresAuth) void router.replace(loginPage(current.fullPath))
  })

  const session = auth.restoreSession()
  router.beforeEach(async (to) => {
    await session
    if (to.meta.requiresAuth && !auth.user) return loginPage(to.fullPath)
    if (auth.user && (to.path === '/login' || to.path === '/register')) return '/workspaces'
  })
}

export default router
