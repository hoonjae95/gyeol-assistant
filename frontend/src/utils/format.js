const dateTime = new Intl.DateTimeFormat("ko-KR", {
  timeZone: "Asia/Seoul",
  year: "numeric",
  month: "2-digit",
  day: "2-digit",
  hour: "2-digit",
  minute: "2-digit",
  second: "2-digit",
  hour12: false,
})

export function formatDateTime(iso) {
  return iso ? dateTime.format(new Date(iso)) : "-"
}

export function formatMs(ms) {
  if (ms === null || ms === undefined) {
    return "-"
  }
  return ms >= 1000 ? `${(ms / 1000).toFixed(1)}초` : `${ms}ms`
}

export function formatScore(score) {
  return score === null || score === undefined ? "-" : score.toFixed(3)
}
