import { createRouter, createWebHistory } from 'vue-router'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      redirect: '/personen'
    },
    {
      path: '/personen',
      name: 'personen',
      component: () => import('../views/PersonenView.vue')
    },
    {
      path: '/gruppen',
      name: 'gruppen',
      component: () => import('../views/GruppenView.vue')
    },
    {
      path: '/nachrichten',
      name: 'nachrichten',
      component: () => import('../views/NachrichtenView.vue')
    }
  ]
})

export default router
