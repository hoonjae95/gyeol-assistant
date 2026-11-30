import { createRouter, createWebHistory } from "vue-router"
import { setUnauthorizedHandler } from "./api/client.js"
import { isLoggedIn } from "./auth/session.js"

export const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: "/", name: "chat", component: () => import("./views/ChatView.vue") },
    { path: "/admin/login", name: "login", component: () => import("./views/admin/LoginView.vue") },
    {
      path: "/admin",
      component: () => import("./views/admin/AdminLayout.vue"),
      meta: { requiresAuth: true },
      children: [
        { path: "", redirect: { name: "documents" } },
        { path: "documents", name: "documents", component: () => import("./views/admin/DocumentsView.vue") },
        { path: "query-logs", name: "query-logs", component: () => import("./views/admin/QueryLogsView.vue") },
        { path: "stats", name: "stats", component: () => import("./views/admin/StatsView.vue") },
      ],
    },
    { path: "/:pathMatch(.*)*", redirect: "/" },
  ],
})

router.beforeEach((to) => {
  if (to.matched.some((record) => record.meta.requiresAuth) && !isLoggedIn.value) {
    return { name: "login", query: { redirect: to.fullPath } }
  }
  return true
})

setUnauthorizedHandler(() => {
  const current = router.currentRoute.value
  if (current.name !== "login") {
    router.push({ name: "login", query: { redirect: current.fullPath } })
  }
})
