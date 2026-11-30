import { computed, ref } from "vue"

// 운영자 토큰은 sessionStorage에 둔다(탭을 닫으면 로그아웃). 저장소 접근이 막힌 환경에서도 메모리로 동작한다.
const STORAGE_KEY = "gyeol.admin.session"

function load() {
  try {
    const raw = sessionStorage.getItem(STORAGE_KEY)
    return raw ? JSON.parse(raw) : null
  } catch {
    return null
  }
}

const session = ref(load())

export const isLoggedIn = computed(() => {
  const current = session.value
  return Boolean(current?.accessToken) && new Date(current.expiresAt).getTime() > Date.now()
})

export function accessToken() {
  return isLoggedIn.value ? session.value.accessToken : null
}

export function saveSession({ accessToken: token, expiresAt }) {
  session.value = { accessToken: token, expiresAt }
  try {
    sessionStorage.setItem(STORAGE_KEY, JSON.stringify(session.value))
  } catch {
    // 저장 실패 시 현재 탭 메모리에서만 유지
  }
}

export function clearSession() {
  session.value = null
  try {
    sessionStorage.removeItem(STORAGE_KEY)
  } catch {
    // 무시
  }
}
