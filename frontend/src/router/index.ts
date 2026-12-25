import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', redirect: '/study' },
    { path: '/study', name: 'study', component: () => import('../views/learner/StudyView.vue'), meta: { fullScreen: true } },
    {
      path: '/login',
      name: 'login',
      component: () => import('../views/auth/LoginView.vue'),
      meta: { public: true, fullScreen: true },
    },
    {
      path: '/register',
      name: 'register',
      component: () => import('../views/auth/RegisterView.vue'),
      meta: { public: true, fullScreen: true },
    },
    {
      // With an id, that scenario's postcard is taken off the line and turned over.
      path: '/scenarios/:scenarioId?',
      name: 'scenarios',
      component: () => import('../views/learner/ScenarioListView.vue'),
      meta: { public: true, fullScreen: true },
    },
    {
      path: '/corrections',
      name: 'corrections',
      component: () => import('../views/learner/CorrectionView.vue'),
    },
    { path: '/level-test', name: 'level-test', component: () => import('../views/learner/LevelTestView.vue'), meta: { fullScreen: true } },
    { path: '/analytics', name: 'analytics', component: () => import('../views/learner/AnalyticsView.vue') },
    { path: '/review', name: 'review', component: () => import('../views/learner/ReviewView.vue') },
    { path: '/vocabulary', name: 'vocabulary', component: () => import('../views/learner/VocabularyView.vue') },
    {
      path: '/my-learning',
      name: 'my-learning',
      component: () => import('../views/learner/MyInstancesView.vue'),
    },
    {
      path: '/profile',
      name: 'profile',
      component: () => import('../views/learner/ProfileView.vue'),
    },
    {
      path: '/admin',
      meta: { admin: true },
      component: () => import('../views/admin/AdminView.vue'),
      children: [
        { path: '', redirect: '/admin/scenarios' },
        { path: 'scenarios', component: () => import('../views/admin/AdminScenariosView.vue') },
        { path: 'paths', component: () => import('../views/admin/AdminPathsView.vue') },
        { path: 'stats', component: () => import('../views/admin/AdminStatsView.vue') },
        { path: 'users', component: () => import('../views/admin/AdminUsersView.vue') },
      ],
    },
    {
      path: '/scenarios/:scenarioId/prep',
      name: 'scenario-prep',
      component: () => import('../views/learner/PrepView.vue'),
      meta: { fullScreen: true },
      // Links from a study path open the book on the map, where the path's unlock rules apply.
      beforeEnter: (to) => (to.query.path ? { name: 'study', query: { prep: to.params.scenarioId } } : true),
    },
    {
      path: '/instances/:instanceId',
      name: 'interaction',
      component: () => import('../views/learner/InteractionView.vue'),
      meta: { fullScreen: true },
    },
  ],
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  if (!to.meta.public && !auth.isAuthenticated) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (to.meta.admin && !auth.isAdmin) {
    return { name: 'scenarios' }
  }
  return true
})

export default router
