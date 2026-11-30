<script setup>
import Button from "primevue/button"
import Textarea from "primevue/textarea"
import { useToast } from "primevue/usetoast"
import { nextTick, onBeforeUnmount, ref } from "vue"
import { chatApi } from "../api/endpoints.js"
import AnswerText from "../components/AnswerText.vue"

const MAX_LENGTH = 500
const EXAMPLES = [
  "보험금 청구할 때 어떤 서류가 필요한가요?",
  "보험금은 청구하고 며칠 안에 받을 수 있어요?",
  "가입한 지 일주일 됐는데 취소할 수 있나요?",
  "보험료를 두 달 못 냈는데 계약이 어떻게 되나요?",
]
// 근거 없음·차단·오류는 답변 대신 안내 카드로 보여준다.
const NOTICE_STYLES = {
  NO_EVIDENCE: { icon: "pi pi-headphones", tone: "border-amber-200 bg-amber-50 text-amber-900" },
  BLOCKED_INPUT: { icon: "pi pi-ban", tone: "border-rose-200 bg-rose-50 text-rose-900" },
  AI_ERROR: { icon: "pi pi-exclamation-triangle", tone: "border-rose-200 bg-rose-50 text-rose-900" },
  SYSTEM_ERROR: { icon: "pi pi-exclamation-triangle", tone: "border-rose-200 bg-rose-50 text-rose-900" },
}

const toast = useToast()
const question = ref("")
const messages = ref([])
const pending = ref(false)
const elapsed = ref(0)
const listEl = ref(null)
let timer = null
let nextId = 1

async function ask(text = question.value) {
  const trimmed = text.trim()
  if (!trimmed || pending.value) {
    return
  }
  messages.value.push({ id: nextId++, role: "user", text: trimmed })
  question.value = ""
  pending.value = true
  startTimer()
  await scrollToEnd()
  try {
    const data = await chatApi.ask(trimmed)
    messages.value.push({ id: nextId++, role: "bot", ...data, openSource: null, rated: null })
  } catch (error) {
    toast.add({ severity: "error", summary: "질문을 보내지 못했습니다", detail: error.message, life: 4000 })
  } finally {
    pending.value = false
    stopTimer()
    await scrollToEnd()
  }
}

async function rate(message, rating) {
  if (message.rated) {
    return
  }
  try {
    await chatApi.feedback(message.queryId, rating)
    message.rated = rating
    toast.add({ severity: "success", summary: "의견 감사합니다", life: 2000 })
  } catch (error) {
    toast.add({ severity: "warn", summary: "평가를 저장하지 못했습니다", detail: error.message, life: 3000 })
  }
}

function toggleSource(message, no) {
  message.openSource = message.openSource === no ? null : no
}

function onKeydown(event) {
  if (event.key === "Enter" && !event.shiftKey && !event.isComposing) {
    event.preventDefault()
    ask()
  }
}

function startTimer() {
  elapsed.value = 0
  timer = setInterval(() => {
    elapsed.value += 1
  }, 1000)
}

function stopTimer() {
  clearInterval(timer)
  timer = null
}

async function scrollToEnd() {
  await nextTick()
  listEl.value?.scrollTo({ top: listEl.value.scrollHeight, behavior: "smooth" })
}

onBeforeUnmount(stopTimer)
</script>

<template>
  <div class="flex h-full flex-col">
    <header class="border-b border-slate-200 bg-white">
      <div class="mx-auto flex max-w-3xl items-center justify-between px-4 py-3">
        <div class="flex items-center gap-2">
          <span class="flex h-9 w-9 items-center justify-center rounded-xl bg-brand-600 font-bold text-white">결</span>
          <div>
            <p class="text-base font-bold text-slate-900">결이</p>
            <p class="text-xs text-slate-500">한결생명 AI 약관 도우미</p>
          </div>
        </div>
        <RouterLink to="/admin" class="text-xs text-slate-400 hover:text-brand-700">운영자</RouterLink>
      </div>
    </header>

    <main ref="listEl" class="flex-1 overflow-y-auto">
      <div class="mx-auto max-w-3xl space-y-4 px-4 py-6">
        <section v-if="messages.length === 0" class="rounded-2xl border border-slate-200 bg-white p-6">
          <h1 class="text-lg font-bold text-slate-900">안녕하세요, 결이입니다.</h1>
          <p class="mt-1 text-sm text-slate-600">
            약관과 자주 묻는 질문에서 근거를 찾아 답하고, 출처를 함께 보여드려요. 근거가 없으면 상담원을 안내해 드려요.
          </p>
          <div class="mt-4 flex flex-wrap gap-2">
            <button
              v-for="example in EXAMPLES"
              :key="example"
              type="button"
              class="rounded-full border border-brand-100 bg-brand-50 px-3 py-1.5 text-sm text-brand-900 hover:border-brand-600"
              @click="ask(example)"
            >
              {{ example }}
            </button>
          </div>
        </section>

        <template v-for="message in messages" :key="message.id">
          <div v-if="message.role === 'user'" class="flex justify-end">
            <p class="max-w-[85%] whitespace-pre-wrap rounded-2xl rounded-br-sm bg-brand-600 px-4 py-2.5 text-white">
              {{ message.text }}
            </p>
          </div>

          <div v-else class="flex justify-start">
            <div class="w-full max-w-[90%] space-y-3">
              <div
                v-if="NOTICE_STYLES[message.resultCode]"
                class="flex gap-3 rounded-2xl border px-4 py-3"
                :class="NOTICE_STYLES[message.resultCode].tone"
              >
                <i :class="NOTICE_STYLES[message.resultCode].icon" class="mt-1" aria-hidden="true" />
                <div class="space-y-1">
                  <p>{{ message.answer }}</p>
                  <p v-if="message.resultCode === 'NO_EVIDENCE'" class="text-sm opacity-80">
                    고객센터 1588-0000 (가상 번호) · 평일 09:00~18:00
                  </p>
                </div>
              </div>

              <div v-else class="rounded-2xl rounded-bl-sm border border-slate-200 bg-white px-4 py-3">
                <AnswerText
                  :text="message.answer"
                  :source-count="message.sources.length"
                  @cite="(no) => toggleSource(message, no)"
                />

                <ol v-if="message.sources.length" class="mt-3 space-y-1.5 border-t border-slate-100 pt-3">
                  <li v-for="source in message.sources" :key="source.no">
                    <button
                      type="button"
                      class="flex w-full items-start gap-2 rounded-lg px-2 py-1.5 text-left text-sm hover:bg-slate-50"
                      :class="message.openSource === source.no ? 'bg-brand-50' : ''"
                      :aria-expanded="message.openSource === source.no"
                      @click="toggleSource(message, source.no)"
                    >
                      <span class="mt-0.5 text-xs font-semibold text-brand-700">[{{ source.no }}]</span>
                      <span class="flex-1">
                        <span class="font-medium text-slate-800">{{ source.documentTitle }}</span>
                        <span v-if="source.sectionLabel" class="text-slate-500"> · {{ source.sectionLabel }}</span>
                        <span v-if="message.openSource === source.no" class="mt-1 block text-slate-600">
                          {{ source.excerpt }}
                        </span>
                      </span>
                    </button>
                  </li>
                </ol>

                <div class="mt-3 flex items-center justify-between border-t border-slate-100 pt-2">
                  <p class="text-xs text-slate-400">최종 보장·지급 여부는 약관과 심사 결과에 따릅니다.</p>
                  <div class="flex gap-1">
                    <Button
                      icon="pi pi-thumbs-up"
                      size="small"
                      :text="message.rated !== 'UP'"
                      rounded
                      aria-label="도움이 됐어요"
                      :disabled="Boolean(message.rated)"
                      @click="rate(message, 'UP')"
                    />
                    <Button
                      icon="pi pi-thumbs-down"
                      size="small"
                      :text="message.rated !== 'DOWN'"
                      severity="secondary"
                      rounded
                      aria-label="아쉬워요"
                      :disabled="Boolean(message.rated)"
                      @click="rate(message, 'DOWN')"
                    />
                  </div>
                </div>
              </div>
            </div>
          </div>
        </template>

        <div v-if="pending" class="flex items-center gap-2 text-sm text-slate-500" role="status">
          <i class="pi pi-spin pi-spinner" aria-hidden="true" />
          약관에서 근거를 찾고 답변을 만드는 중이에요… {{ elapsed }}초
        </div>
      </div>
    </main>

    <footer class="border-t border-slate-200 bg-white">
      <form class="mx-auto flex max-w-3xl items-end gap-2 px-4 py-3" @submit.prevent="ask()">
        <Textarea
          v-model="question"
          :maxlength="MAX_LENGTH"
          rows="1"
          auto-resize
          class="max-h-40 flex-1"
          placeholder="약관이나 보험 이용 방법을 물어보세요 (Enter 전송, Shift+Enter 줄바꿈)"
          aria-label="질문 입력"
          :disabled="pending"
          @keydown="onKeydown"
        />
        <Button type="submit" icon="pi pi-send" aria-label="보내기" :disabled="pending || !question.trim()" />
      </form>
      <p class="pb-3 text-center text-xs text-slate-400">
        가상 보험사 "한결생명"의 포트폴리오 데모입니다. 실제 보험 상담이 아니며 개인정보를 입력하지 마세요.
      </p>
    </footer>
  </div>
</template>
