<script setup>
import Button from "primevue/button"
import Column from "primevue/column"
import DataTable from "primevue/datatable"
import DatePicker from "primevue/datepicker"
import Select from "primevue/select"
import Tag from "primevue/tag"
import { useToast } from "primevue/usetoast"
import { onMounted, ref } from "vue"
import { useRoute } from "vue-router"
import { adminApi } from "../../api/endpoints.js"
import QueryLogDrawer from "../../components/QueryLogDrawer.vue"
import { codeInfo, RATINGS, RESULT_CODES, toOptions } from "../../constants/codes.js"
import { formatDateTime, formatMs, formatScore } from "../../utils/format.js"

const PAGE_SIZE = 20
const route = useRoute()
const toast = useToast()

const filters = ref({
  range: null,
  resultCode: typeof route.query.resultCode === "string" ? route.query.resultCode : null,
  rating: typeof route.query.rating === "string" ? route.query.rating : null,
})
const rows = ref([])
const total = ref(0)
const page = ref(0)
const loading = ref(false)
const selectedId = ref(null)

function periodQuery() {
  const [start, end] = filters.value.range ?? []
  if (!start) {
    return {}
  }
  // 종료일은 그날 끝까지 포함하도록 다음 날 0시(미만)로 보낸다.
  const to = new Date(end ?? start)
  to.setDate(to.getDate() + 1)
  return { from: start.toISOString(), to: to.toISOString() }
}

async function load(targetPage = 0) {
  loading.value = true
  try {
    const data = await adminApi.queryLogs({
      ...periodQuery(),
      resultCode: filters.value.resultCode,
      rating: filters.value.rating,
      page: targetPage,
      size: PAGE_SIZE,
    })
    rows.value = data.items
    total.value = data.total
    page.value = data.page
  } catch (error) {
    toast.add({ severity: "error", summary: "질의 로그를 불러오지 못했습니다", detail: error.message, life: 4000 })
  } finally {
    loading.value = false
  }
}

function reset() {
  filters.value = { range: null, resultCode: null, rating: null }
  load()
}

onMounted(() => load())
</script>

<template>
  <section class="space-y-4">
    <div>
      <h1 class="text-xl font-bold text-slate-900">질의 로그</h1>
      <p class="text-sm text-slate-500">질문은 개인정보를 가린 값만 저장됩니다. 행을 누르면 근거·지연 상세를 봅니다.</p>
    </div>

    <form class="flex flex-wrap items-end gap-2 rounded-xl border border-slate-200 bg-white p-3" @submit.prevent="load()">
      <label class="space-y-1">
        <span class="block text-xs text-slate-500">기간</span>
        <DatePicker v-model="filters.range" selection-mode="range" date-format="yy-mm-dd" show-button-bar
          placeholder="전체" class="w-60" />
      </label>
      <label class="space-y-1">
        <span class="block text-xs text-slate-500">결과</span>
        <Select v-model="filters.resultCode" :options="toOptions(RESULT_CODES)" option-label="label"
          option-value="value" placeholder="전체" show-clear class="w-40" />
      </label>
      <label class="space-y-1">
        <span class="block text-xs text-slate-500">피드백</span>
        <Select v-model="filters.rating" :options="toOptions(RATINGS)" option-label="label" option-value="value"
          placeholder="전체" show-clear class="w-40" />
      </label>
      <Button type="submit" label="조회" icon="pi pi-search" />
      <Button label="초기화" text severity="secondary" @click="reset" />
    </form>

    <DataTable
      :value="rows"
      :loading="loading"
      lazy
      paginator
      :rows="PAGE_SIZE"
      :total-records="total"
      :first="page * PAGE_SIZE"
      data-key="id"
      row-hover
      class="cursor-pointer rounded-xl border border-slate-200"
      @page="(event) => load(event.page)"
      @row-click="(event) => (selectedId = event.data.id)"
    >
      <template #empty>조건에 맞는 질의가 없습니다.</template>
      <Column header="시각" class="w-44">
        <template #body="{ data }">{{ formatDateTime(data.createdAt) }}</template>
      </Column>
      <Column field="question" header="질문">
        <template #body="{ data }"><span class="line-clamp-2">{{ data.question }}</span></template>
      </Column>
      <Column header="결과" class="w-28">
        <template #body="{ data }">
          <Tag :value="codeInfo(RESULT_CODES, data.resultCode).label"
            :severity="codeInfo(RESULT_CODES, data.resultCode).severity" />
        </template>
      </Column>
      <Column header="점수" class="w-20">
        <template #body="{ data }">{{ formatScore(data.topScore) }}</template>
      </Column>
      <Column header="소요" class="w-20">
        <template #body="{ data }">{{ formatMs(data.totalLatencyMs) }}</template>
      </Column>
      <Column header="피드백" class="w-20">
        <template #body="{ data }">{{ data.rating === "UP" ? "👍" : data.rating === "DOWN" ? "👎" : "" }}</template>
      </Column>
    </DataTable>

    <QueryLogDrawer :query-id="selectedId" @close="selectedId = null" />
  </section>
</template>
