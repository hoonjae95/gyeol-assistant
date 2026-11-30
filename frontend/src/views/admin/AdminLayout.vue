<script setup>
import { useRouter } from "vue-router"
import { clearSession } from "../../auth/session.js"

const router = useRouter()
const MENUS = [
  { name: "documents", label: "문서 관리", icon: "pi pi-file" },
  { name: "query-logs", label: "질의 로그", icon: "pi pi-list" },
  { name: "stats", label: "통계·보강 대상", icon: "pi pi-chart-bar" },
]

function logout() {
  clearSession()
  router.replace({ name: "login" })
}
</script>

<template>
  <div class="flex min-h-full">
    <aside class="flex w-56 shrink-0 flex-col border-r border-slate-200 bg-white">
      <div class="flex items-center gap-2 px-4 py-4">
        <span class="flex h-8 w-8 items-center justify-center rounded-lg bg-brand-600 text-sm font-bold text-white">결</span>
        <span class="font-bold text-slate-900">결이 운영자</span>
      </div>
      <nav class="flex-1 space-y-1 px-2">
        <RouterLink
          v-for="menu in MENUS"
          :key="menu.name"
          :to="{ name: menu.name }"
          class="flex items-center gap-2 rounded-lg px-3 py-2 text-sm text-slate-600 hover:bg-slate-50"
          active-class="!bg-brand-50 !text-brand-700 font-semibold"
        >
          <i :class="menu.icon" aria-hidden="true" />
          {{ menu.label }}
        </RouterLink>
      </nav>
      <div class="space-y-1 border-t border-slate-100 p-2">
        <RouterLink to="/" class="block rounded-lg px-3 py-2 text-sm text-slate-500 hover:bg-slate-50">
          고객 화면 열기
        </RouterLink>
        <button
          type="button"
          class="flex w-full items-center gap-2 rounded-lg px-3 py-2 text-left text-sm text-slate-500 hover:bg-slate-50"
          @click="logout"
        >
          <i class="pi pi-sign-out" aria-hidden="true" />
          로그아웃
        </button>
      </div>
    </aside>
    <main class="min-w-0 flex-1 p-6">
      <RouterView />
    </main>
  </div>
</template>
