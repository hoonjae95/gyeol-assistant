<script setup>
import Drawer from "primevue/drawer"
import Tag from "primevue/tag"
import { useToast } from "primevue/usetoast"
import { computed, ref, watch } from "vue"
import { adminApi } from "../api/endpoints.js"
import { codeInfo, RATINGS, RESULT_CODES } from "../constants/codes.js"
import { formatDateTime, formatMs, formatScore } from "../utils/format.js"
import AnswerText from "./AnswerText.vue"

const props = defineProps({ queryId: { type: Number, default: null } })
const emit = defineEmits(["close"])

const toast = useToast()
const detail = ref(null)
const loading = ref(false)
const visible = computed({
  get: () => props.queryId !== null,
  set: (open) => {
    if (!open) {
      emit("close")
    }
  },
})

// jsonb는 키 순서를 보존하지 않으므로 파이프라인 실행 순서로 다시 정렬한다. 모르는 단계는 뒤로.
const STEP_ORDER = ["validate", "retrieve", "rerank", "guard", "generate", "observe"]

function stepRank(name) {
  const index = STEP_ORDER.indexOf(name)
  return index === -1 ? STEP_ORDER.length : index
}

const steps = computed(() => {
  if (!detail.value) {
    return []
  }
  const entries = Object.entries(detail.value.stepLatencyMs).sort(([a], [b]) => stepRank(a) - stepRank(b))
  const max = Math.max(1, ...entries.map(([, ms]) => ms))
  return entries.map(([name, ms]) => ({ name, ms, width: `${Math.max(2, (ms / max) * 100)}%` }))
})

watch(
  () => props.queryId,
  async (id) => {
    detail.value = null
    if (id === null) {
      return
    }
    loading.value = true
    try {
      detail.value = await adminApi.queryLog(id)
    } catch (error) {
      toast.add({ severity: "error", summary: "상세를 불러오지 못했습니다", detail: error.message, life: 4000 })
    } finally {
      loading.value = false
    }
  },
)
</script>

<template>
  <Drawer v-model:visible="visible" position="right" header="질의 상세" class="!w-full md:!w-[40rem]">
    <div v-if="loading" class="text-sm text-slate-500"><i class="pi pi-spin pi-spinner" aria-hidden="true" /> 불러오는 중…</div>
    <div v-else-if="detail" class="space-y-5 text-sm">
      <div class="flex flex-wrap items-center gap-2">
        <Tag :value="codeInfo(RESULT_CODES, detail.resultCode).label"
          :severity="codeInfo(RESULT_CODES, detail.resultCode).severity" />
        <span class="text-slate-500">{{ formatDateTime(detail.createdAt) }}</span>
        <span class="text-slate-400">#{{ detail.id }}</span>
      </div>

      <section class="space-y-1">
        <h3 class="font-semibold text-slate-700">질문 (마스킹)</h3>
        <p class="rounded-lg bg-slate-50 p-3">{{ detail.question }}</p>
      </section>

      <section v-if="detail.answer" class="space-y-1">
        <h3 class="font-semibold text-slate-700">답변</h3>
        <div class="rounded-lg bg-slate-50 p-3">
          <AnswerText :text="detail.answer" :source-count="detail.sources.length" />
        </div>
      </section>

      <section class="grid grid-cols-2 gap-2">
        <div class="rounded-lg border border-slate-200 p-2"><p class="text-xs text-slate-500">모델</p>{{ detail.model ?? "-" }}</div>
        <div class="rounded-lg border border-slate-200 p-2"><p class="text-xs text-slate-500">벡터 최고 점수</p>{{ formatScore(detail.topScore) }}</div>
        <div class="rounded-lg border border-slate-200 p-2"><p class="text-xs text-slate-500">총 소요</p>{{ formatMs(detail.totalLatencyMs) }}</div>
        <div class="rounded-lg border border-slate-200 p-2"><p class="text-xs text-slate-500">traceId</p><span class="break-all font-mono text-xs">{{ detail.traceId }}</span></div>
      </section>

      <section class="space-y-2">
        <h3 class="font-semibold text-slate-700">단계별 지연</h3>
        <div v-for="step in steps" :key="step.name" class="flex items-center gap-2">
          <span class="w-20 shrink-0 text-slate-600">{{ step.name }}</span>
          <div class="h-2 flex-1 rounded bg-slate-100"><div class="h-2 rounded bg-brand-600" :style="{ width: step.width }" /></div>
          <span class="w-16 shrink-0 text-right text-slate-500">{{ formatMs(step.ms) }}</span>
        </div>
      </section>

      <section class="space-y-2">
        <h3 class="font-semibold text-slate-700">근거 청크 ({{ detail.sources.length }})</h3>
        <p v-if="detail.sources.length === 0" class="text-slate-500">근거로 쓴 청크가 없습니다.</p>
        <article v-for="source in detail.sources" :key="source.rank" class="space-y-1 rounded-lg border border-slate-200 p-3">
          <p class="flex flex-wrap items-center gap-2">
            <span class="font-semibold text-brand-700">[{{ source.rank }}]</span>
            <span class="font-medium">{{ source.documentTitle ?? "(삭제된 청크)" }}</span>
            <span v-if="source.sectionLabel" class="text-slate-500">· {{ source.sectionLabel }}</span>
          </p>
          <p class="text-xs text-slate-500">RRF {{ formatScore(source.score) }} · 검색기 {{ source.retrievers }}</p>
          <p v-if="source.content" class="whitespace-pre-wrap text-slate-600">{{ source.content }}</p>
        </article>
      </section>

      <section class="space-y-1">
        <h3 class="font-semibold text-slate-700">고객 피드백</h3>
        <p v-if="!detail.feedback" class="text-slate-500">없음</p>
        <p v-else>
          {{ codeInfo(RATINGS, detail.feedback.rating).label }}
          <span v-if="detail.feedback.comment" class="text-slate-600">— {{ detail.feedback.comment }}</span>
        </p>
      </section>
    </div>
  </Drawer>
</template>
