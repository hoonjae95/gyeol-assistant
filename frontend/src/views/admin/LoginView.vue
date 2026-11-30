<script setup>
import Button from "primevue/button"
import InputText from "primevue/inputtext"
import Message from "primevue/message"
import Password from "primevue/password"
import { ref } from "vue"
import { useRoute, useRouter } from "vue-router"
import { authApi } from "../../api/endpoints.js"
import { saveSession } from "../../auth/session.js"

const route = useRoute()
const router = useRouter()
const username = ref("admin")
const password = ref("")
const error = ref("")
const loading = ref(false)

async function login() {
  error.value = ""
  loading.value = true
  try {
    saveSession(await authApi.login(username.value, password.value))
    const redirect = typeof route.query.redirect === "string" && route.query.redirect.startsWith("/admin")
    router.replace(redirect ? route.query.redirect : "/admin")
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="flex min-h-full items-center justify-center px-4">
    <form class="w-full max-w-sm space-y-4 rounded-2xl border border-slate-200 bg-white p-6" @submit.prevent="login">
      <div>
        <p class="text-lg font-bold text-slate-900">결이 운영자</p>
        <p class="text-sm text-slate-500">문서·질의 로그 관리 화면</p>
      </div>
      <Message v-if="error" severity="error" :closable="false">{{ error }}</Message>
      <label class="block space-y-1">
        <span class="text-sm text-slate-600">아이디</span>
        <InputText v-model="username" class="w-full" autocomplete="username" />
      </label>
      <label class="block space-y-1">
        <span class="text-sm text-slate-600">비밀번호</span>
        <Password v-model="password" class="w-full" input-class="w-full" :feedback="false" toggle-mask
          autocomplete="current-password" />
      </label>
      <Button type="submit" label="로그인" class="w-full" :loading="loading" :disabled="!username || !password" />
      <RouterLink to="/" class="block text-center text-xs text-slate-400 hover:text-brand-700">고객 화면으로</RouterLink>
    </form>
  </div>
</template>
