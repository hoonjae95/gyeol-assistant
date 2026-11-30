import { request } from "./client.js"

export const chatApi = {
  ask: (question) => request("/api/v1/chat", { method: "POST", json: { question } }),
  feedback: (queryId, rating, comment) =>
    request(`/api/v1/chat/${queryId}/feedback`, { method: "POST", json: { rating, comment } }),
}

export const authApi = {
  login: (username, password) => request("/api/v1/auth/login", { method: "POST", json: { username, password } }),
}

export const adminApi = {
  documents: () => request("/api/v1/admin/documents", { auth: true }),
  upload: ({ title, docType, file }) => {
    const form = new FormData()
    form.append("title", title)
    form.append("docType", docType)
    form.append("file", file)
    return request("/api/v1/admin/documents", { method: "POST", form, auth: true })
  },
  reindex: (id) => request(`/api/v1/admin/documents/${id}/reindex`, { method: "POST", auth: true }),
  queryLogs: (query) => request("/api/v1/admin/query-logs", { query, auth: true }),
  queryLog: (id) => request(`/api/v1/admin/query-logs/${id}`, { auth: true }),
  summary: (query) => request("/api/v1/admin/stats/summary", { query, auth: true }),
}
