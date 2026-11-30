<script setup>
import Button from "primevue/button"
import Column from "primevue/column"
import DataTable from "primevue/datatable"
import Dialog from "primevue/dialog"
import InputText from "primevue/inputtext"
import Select from "primevue/select"
import Tag from "primevue/tag"
import { useToast } from "primevue/usetoast"
import { computed, onBeforeUnmount, onMounted, ref, watch } from "vue"
import { adminApi } from "../../api/endpoints.js"
import { codeInfo, DOCUMENT_STATUSES, DOCUMENT_TYPES, toOptions } from "../../constants/codes.js"
import { formatDateTime } from "../../utils/format.js"

const POLL_MS = 3000
const IN_PROGRESS = ["PENDING", "PROCESSING"]
const ACCEPT = ".pdf,.txt,.md"

const toast = useToast()
const documents = ref([])
const loading = ref(false)
const dialogOpen = ref(false)
const uploading = ref(false)
const form = ref({ title: "", docType: "TERMS", file: null })
let pollTimer = null

const hasInProgress = computed(() => documents.value.some((doc) => IN_PROGRESS.includes(doc.status)))

async function load() {
  loading.value = documents.value.length === 0
  try {
    documents.value = await adminApi.documents()
  } catch (error) {
    toast.add({ severity: "error", summary: "문서 목록을 불러오지 못했습니다", detail: error.message, life: 4000 })
  } finally {
    loading.value = false
  }
}

// 인덱싱 중인 문서가 있을 때만 주기적으로 다시 읽는다.
watch(hasInProgress, (active) => {
  clearInterval(pollTimer)
  pollTimer = active ? setInterval(load, POLL_MS) : null
})

function openUpload() {
  form.value = { title: "", docType: "TERMS", file: null }
  dialogOpen.value = true
}

function onFileChange(event) {
  const [file] = event.target.files
  form.value.file = file ?? null
  if (file && !form.value.title) {
    form.value.title = file.name.replace(/\.[^.]+$/, "")
  }
}

async function upload() {
  uploading.value = true
  try {
    await adminApi.upload(form.value)
    dialogOpen.value = false
    toast.add({ severity: "success", summary: "업로드했습니다. 인덱싱을 시작합니다.", life: 3000 })
    await load()
  } catch (error) {
    toast.add({ severity: "error", summary: "업로드 실패", detail: error.message, life: 4000 })
  } finally {
    uploading.value = false
  }
}

async function reindex(doc) {
  try {
    await adminApi.reindex(doc.id)
    toast.add({ severity: "info", summary: `"${doc.title}" 재처리를 요청했습니다.`, life: 3000 })
    await load()
  } catch (error) {
    toast.add({ severity: "error", summary: "재처리 실패", detail: error.message, life: 4000 })
  }
}

onMounted(load)
onBeforeUnmount(() => clearInterval(pollTimer))
</script>

<template>
  <section class="space-y-4">
    <div class="flex items-center justify-between">
      <div>
        <h1 class="text-xl font-bold text-slate-900">문서 관리</h1>
        <p class="text-sm text-slate-500">약관·FAQ를 올리면 조항 단위로 나눠 임베딩합니다.</p>
      </div>
      <div class="flex gap-2">
        <Button icon="pi pi-refresh" severity="secondary" outlined aria-label="새로고침" @click="load" />
        <Button label="문서 업로드" icon="pi pi-upload" @click="openUpload" />
      </div>
    </div>

    <DataTable :value="documents" :loading="loading" data-key="id" striped-rows class="rounded-xl border border-slate-200">
      <template #empty>등록된 문서가 없습니다.</template>
      <Column field="id" header="ID" class="w-16" />
      <Column field="title" header="제목" />
      <Column header="유형" class="w-24">
        <template #body="{ data }">{{ codeInfo(DOCUMENT_TYPES, data.docType).label }}</template>
      </Column>
      <Column header="상태" class="w-28">
        <template #body="{ data }">
          <Tag :value="codeInfo(DOCUMENT_STATUSES, data.status).label"
            :severity="codeInfo(DOCUMENT_STATUSES, data.status).severity" />
        </template>
      </Column>
      <Column field="chunkCount" header="청크" class="w-20" />
      <Column header="실패 사유">
        <template #body="{ data }">
          <span class="text-sm text-rose-700">{{ data.failureReason ?? "" }}</span>
        </template>
      </Column>
      <Column header="수정 시각" class="w-48">
        <template #body="{ data }">{{ formatDateTime(data.updatedAt) }}</template>
      </Column>
      <Column header="" class="w-28">
        <template #body="{ data }">
          <Button label="재처리" size="small" text :disabled="IN_PROGRESS.includes(data.status)" @click="reindex(data)" />
        </template>
      </Column>
    </DataTable>

    <Dialog v-model:visible="dialogOpen" modal header="문서 업로드" class="w-full max-w-md">
      <form class="space-y-4" @submit.prevent="upload">
        <label class="block space-y-1">
          <span class="text-sm text-slate-600">파일 (PDF·TXT·MD, 최대 5MB)</span>
          <input type="file" :accept="ACCEPT" class="block w-full text-sm" @change="onFileChange" />
        </label>
        <label class="block space-y-1">
          <span class="text-sm text-slate-600">제목</span>
          <InputText v-model="form.title" class="w-full" maxlength="200" />
        </label>
        <label class="block space-y-1">
          <span class="text-sm text-slate-600">유형</span>
          <Select v-model="form.docType" :options="toOptions(DOCUMENT_TYPES)" option-label="label" option-value="value"
            class="w-full" />
        </label>
        <div class="flex justify-end gap-2">
          <Button label="취소" text severity="secondary" @click="dialogOpen = false" />
          <Button type="submit" label="업로드" :loading="uploading" :disabled="!form.file || !form.title.trim()" />
        </div>
      </form>
    </Dialog>
  </section>
</template>
