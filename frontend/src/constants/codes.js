// 백엔드 Enum 값 → 화면 표시. 값이 추가되면 여기에 한 줄만 더한다.
export const RESULT_CODES = {
  ANSWERED: { label: "답변", severity: "success" },
  NO_EVIDENCE: { label: "근거 없음", severity: "warn" },
  BLOCKED_INPUT: { label: "입력 차단", severity: "danger" },
  AI_ERROR: { label: "AI 오류", severity: "danger" },
  SYSTEM_ERROR: { label: "시스템 오류", severity: "danger" },
}

export const DOCUMENT_STATUSES = {
  PENDING: { label: "대기", severity: "secondary" },
  PROCESSING: { label: "처리 중", severity: "info" },
  INDEXED: { label: "완료", severity: "success" },
  FAILED: { label: "실패", severity: "danger" },
}

export const DOCUMENT_TYPES = {
  TERMS: { label: "약관" },
  FAQ: { label: "FAQ" },
}

export const RATINGS = {
  UP: { label: "👍 도움됨" },
  DOWN: { label: "👎 아쉬움" },
}

export function toOptions(codes) {
  return Object.entries(codes).map(([value, { label }]) => ({ value, label }))
}

export function codeInfo(codes, value) {
  return codes[value] ?? { label: value ?? "-", severity: "secondary" }
}
