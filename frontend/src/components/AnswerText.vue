<script setup>
import { computed } from "vue"

// 답변 문자열을 토큰으로 나눠 템플릿으로 그린다. v-html을 쓰지 않으므로 모델 출력에 태그가 섞여도 실행되지 않는다.
const props = defineProps({
  text: { type: String, default: "" },
  sourceCount: { type: Number, default: 0 },
})
const emit = defineEmits(["cite"])

const TOKEN = /(\[\d+\])|\*\*([^*]+)\*\*/g

const lines = computed(() =>
  props.text
    .split(/\n+/)
    .map((line) => line.trim())
    .filter(Boolean)
    .map(tokenize),
)

function tokenize(line) {
  const tokens = []
  let last = 0
  for (const match of line.matchAll(TOKEN)) {
    if (match.index > last) {
      tokens.push({ type: "text", value: line.slice(last, match.index) })
    }
    if (match[1]) {
      const no = Number(match[1].slice(1, -1))
      tokens.push(no >= 1 && no <= props.sourceCount ? { type: "cite", no } : { type: "text", value: match[1] })
    } else {
      tokens.push({ type: "bold", value: match[2] })
    }
    last = match.index + match[0].length
  }
  if (last < line.length) {
    tokens.push({ type: "text", value: line.slice(last) })
  }
  return tokens
}
</script>

<template>
  <div class="space-y-2 leading-relaxed">
    <p v-for="(tokens, i) in lines" :key="i">
      <template v-for="(token, j) in tokens" :key="j">
        <strong v-if="token.type === 'bold'">{{ token.value }}</strong>
        <button
          v-else-if="token.type === 'cite'"
          type="button"
          class="mx-0.5 inline-flex h-5 min-w-5 items-center justify-center rounded-full bg-brand-100 px-1 align-text-top text-xs font-semibold text-brand-700 hover:bg-brand-600 hover:text-white"
          :aria-label="`출처 ${token.no}번 보기`"
          @click="emit('cite', token.no)"
        >
          {{ token.no }}
        </button>
        <template v-else>{{ token.value }}</template>
      </template>
    </p>
  </div>
</template>
