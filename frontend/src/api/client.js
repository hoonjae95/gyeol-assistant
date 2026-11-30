import { accessToken, clearSession } from "../auth/session.js"

/** 백엔드 공통 응답(ApiResponse)의 실패를 나타낸다. code는 A001, C004 같은 에러 코드. */
export class ApiError extends Error {
  constructor(status, code, message, traceId) {
    super(message)
    this.status = status
    this.code = code
    this.traceId = traceId
  }
}

const NETWORK_MESSAGE = "서버에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요."
let onUnauthorized = () => {}

/** 운영자 토큰이 만료·위조되어 401이 오면 호출할 처리(라우터에서 로그인 화면으로 보냄). */
export function setUnauthorizedHandler(handler) {
  onUnauthorized = handler
}

export async function request(path, { method = "GET", query, json, form, auth = false } = {}) {
  const headers = {}
  let body
  if (json !== undefined) {
    headers["Content-Type"] = "application/json"
    body = JSON.stringify(json)
  } else if (form) {
    body = form
  }
  if (auth) {
    const token = accessToken()
    if (token) {
      headers.Authorization = `Bearer ${token}`
    }
  }

  let response
  try {
    response = await fetch(withQuery(path, query), { method, headers, body })
  } catch {
    throw new ApiError(0, "NETWORK", NETWORK_MESSAGE)
  }
  const payload = await response.json().catch(() => null)
  if (!payload) {
    throw new ApiError(response.status, "UNKNOWN", NETWORK_MESSAGE)
  }
  if (!payload.success) {
    if (auth && response.status === 401) {
      clearSession()
      onUnauthorized()
    }
    throw new ApiError(response.status, payload.code, payload.message, payload.traceId)
  }
  return payload.data
}

function withQuery(path, query) {
  if (!query) {
    return path
  }
  const params = new URLSearchParams()
  for (const [key, value] of Object.entries(query)) {
    if (value !== undefined && value !== null && value !== "") {
      params.set(key, String(value))
    }
  }
  const text = params.toString()
  return text ? `${path}?${text}` : path
}
