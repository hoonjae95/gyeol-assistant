<script setup>
import SelectButton from "primevue/selectbutton"
import { useToast } from "primevue/usetoast"
import { computed, onMounted, ref, watch } from "vue"
import { adminApi } from "../../api/endpoints.js"
import QueryLogDrawer from "../../components/QueryLogDrawer.vue"
import { codeInfo, RESULT_CODES } from "../../constants/codes.js"
import { formatDateTime, formatMs } from "../../utils/format.js"

const DAY_MS = 24 * 60 * 60 * 1000
const PERIODS = [
  { label: "오늘", days: 1 },
  { label: "7일", days: 7 },
  { label: "30일", days: 30 },
  { label: "전체", days: null },
]
const LIST_SIZE = 10

const toast = useToast()
const period = ref(PERIODS[1])
const summary = ref(null)
const downList = ref([])
const noEvidenceList = ref([])
const selectedId = ref(null)

const answeredRate = computed(() => {
  const s = summary.value
  if (!s?.totalQueries) {
    return "-"
  }
  return `${Math.round(((s.byResultCode.ANSWERED ?? 0) / s.totalQueries) * 100)}%`
})

const breakdown = computed(() => {
  const s = summary.value
  if (!s?.totalQueries) {
    return []
  }
  return Object.entries(s.byResultCode).map(([code, count]) => ({
    code,
    count,
    width: `${(count / s.totalQueries) * 100}%`,
  }))
})

function periodQuery() {
  if (!period.value.days) {
    return {}
  }
  return { from: new Date(Date.now() - period.value.days * DAY_MS).toISOString() }
}

async function load() {
  const query = periodQuery()
  try {
    const [stats, down, noEvidence] = await Promise.all([
      adminApi.summary(query),
      adminApi.queryLogs({ ...query, rating: "DOWN", size: LIST_SIZE }),
      adminApi.queryLogs({ ...query, resultCode: "NO_EVIDENCE", size: LIST_SIZE }),
    ])
    summary.value = stats
    downList.value = down.items
    noEvidenceList.value = noEvidence.items
  } catch (error) {
    toast.add({ severity: "error", summary: "통계를 불러오지 못했습니다", detail: error.message, life: 4000 })
  }
}

watch(period, load)
onMounted(load)
</script>

<template>
  <section class="space-y-5">
    <div class="flex flex-wrap items-center justify-between gap-3">
      <div>
        <h1 class="text-xl font-bold text-slate-900">통계·보강 대상</h1>
        <p class="text-sm text-slate-500">근거를 못 찾았거나 👎를 받은 질문은 문서를 보강할 후보입니다.</p>
      </div>
      <SelectButton v-model="period" :options="PERIODS" option-label="label" :allow-empty="false" />
    </div>

    <div v-if="summary" class="grid grid-cols-2 gap-3 md:grid-cols-5">
      <div class="rounded-xl border border-slate-200 bg-white p-4">
        <p class="text-xs text-slate-500">전체 질의</p>
        <p class="text-2xl font-bold">{{ summary.totalQueries }}</p>
      </div>
      <div class="rounded-xl border border-slate-200 bg-white p-4">
        <p class="text-xs text-slate-500">답변 비율</p>
        <p class="text-2xl font-bold">{{ answeredRate }}</p>
      </div>
      <div class="rounded-xl border border-slate-200 bg-white p-4">
        <p class="text-xs text-slate-500">근거 없음</p>
        <p class="text-2xl font-bold">{{ summary.byResultCode.NO_EVIDENCE ?? 0 }}</p>
      </div>
      <div class="rounded-xl border border-slate-200 bg-white p-4">
        <p class="text-xs text-slate-500">👍 / 👎</p>
        <p class="text-2xl font-bold">{{ summary.feedbackUp }} / {{ summary.feedbackDown }}</p>
      </div>
      <div class="rounded-xl border border-slate-200 bg-white p-4">
        <p class="text-xs text-slate-500">답변 평균 소요</p>
        <p class="text-2xl font-bold">{{ formatMs(summary.answeredAvgLatencyMs) }}</p>
      </div>
    </div>

    <div v-if="breakdown.length" class="space-y-2 rounded-xl border border-slate-200 bg-white p-4">
      <h2 class="text-sm font-semibold text-slate-700">결과 코드별</h2>
      <div v-for="row in breakdown" :key="row.code" class="flex items-center gap-2 text-sm">
        <span class="w-24 shrink-0">{{ codeInfo(RESULT_CODES, row.code).label }}</span>
        <div class="h-3 flex-1 rounded bg-slate-100"><div class="h-3 rounded bg-brand-600" :style="{ width: row.width }" /></div>
        <span class="w-10 shrink-0 text-right text-slate-600">{{ row.count }}</span>
      </div>
    </div>

    <div class="grid gap-4 lg:grid-cols-2">
      <div v-for="list in [
        { title: '👎 받은 질문', items: downList, link: { name: 'query-logs', query: { rating: 'DOWN' } } },
        { title: '근거를 못 찾은 질문', items: noEvidenceList, link: { name: 'query-logs', query: { resultCode: 'NO_EVIDENCE' } } },
      ]" :key="list.title" class="rounded-xl border border-slate-200 bg-white p-4">
        <div class="mb-2 flex items-center justify-between">
          <h2 class="text-sm font-semibold text-slate-700">{{ list.title }}</h2>
          <RouterLink :to="list.link" class="text-xs text-brand-700 hover:underline">전체 보기</RouterLink>
        </div>
        <p v-if="list.items.length === 0" class="text-sm text-slate-500">없습니다.</p>
        <ul class="divide-y divide-slate-100">
          <li v-for="item in list.items" :key="item.id">
            <button type="button" class="w-full py-2 text-left text-sm hover:bg-slate-50" @click="selectedId = item.id">
              <span class="line-clamp-1 text-slate-800">{{ item.question }}</span>
              <span class="text-xs text-slate-400">{{ formatDateTime(item.createdAt) }}</span>
            </button>
          </li>
        </ul>
      </div>
    </div>

    <QueryLogDrawer :query-id="selectedId" @close="selectedId = null" />
  </section>
</template>
