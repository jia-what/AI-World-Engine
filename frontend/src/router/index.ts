import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', redirect: '/scenarios' },
    {
      path: '/login',
      name: 'login',
      component: () => import('../views/auth/LoginView.vue'),
      meta: { public: true },
    },
    {
      path: '/register',
      name: 'register',
      component: () => import('../views/auth/RegisterView.vue'),
      meta: { public: true },
    },
    {
      path: '/scenarios',
      name: 'scenarios',
      component: () => import('../views/learner/ScenarioListView.vue'),
    },
    {
      path: '/my-learning',
      name: 'my-learning',
      component: () => import('../views/learner/MyInstancesView.vue'),
    },
    {
      path: '/scenarios/:scenarioId',
      name: 'scenario-detail',
      component: () => import('../views/learner/ScenarioDetailView.vue'),
    },
    {
      path: '/instances/:instanceId',
      name: 'interaction',
      component: () => import('../views/learner/InteractionView.vue'),
    },
  ],
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  if (!to.meta.public && !auth.isAuthenticated) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  return true
})

export default router
