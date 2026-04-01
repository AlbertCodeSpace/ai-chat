<template>
  <div class="h-screen flex bg-base-200">
    <!-- 左侧：话题列表 -->
    <aside class="w-64 bg-base-100 flex flex-col border-r border-base-300">
      <div class="p-3">
        <button class="btn btn-primary btn-sm w-full" @click="createTopic">
          + 新对话
        </button>
      </div>

      <div class="flex-1 overflow-y-auto">
        <ul class="menu p-2">
          <li v-for="topic in topics" :key="topic.id">
            <a
                :class="{ 'active': currentTopicId === topic.id }"
                class="flex justify-between items-center"
                @click="selectTopic(topic)"
            >
              <input
                  v-if="editingTopicId === topic.id"
                  v-model="editingTitle"
                  class="input input-xs input-bordered flex-1 mr-1"
                  @click.stop
                  @keyup.enter="confirmEdit(topic)"
                  @keyup.escape="cancelEdit"
                  @blur="confirmEdit(topic)"
              />
              <span v-else class="truncate flex-1" @dblclick.stop="startEdit(topic)">
                {{ topic.title }}
              </span>
              <button
                  class="btn btn-ghost btn-xs"
                  @click.stop="deleteTopic(topic.id)"
              >
                ✕
              </button>
            </a>
          </li>
        </ul>

        <div v-if="topics.length === 0" class="text-center text-base-content/50 p-4 text-sm">
          暂无对话，点击上方按钮创建
        </div>
      </div>

      <div class="p-3 border-t border-base-300 flex justify-between items-center">
        <span class="text-sm">{{ authStore.username }}</span>
        <button class="btn btn-ghost btn-xs" @click="handleLogout">退出</button>
      </div>
    </aside>

    <!-- 右侧：聊天区域 -->
    <main class="flex-1 flex flex-col">
      <header class="h-14 flex items-center px-4 border-b border-base-300 bg-base-100">
        <h2 class="text-lg font-medium">
          {{ currentTopic?.title || '选择或创建一个对话' }}
        </h2>
      </header>

      <!-- 消息列表 -->
      <div ref="messageListRef" class="flex-1 overflow-y-auto p-4 space-y-4">
        <div v-if="!currentTopicId" class="h-full flex items-center justify-center text-base-content/50">
          ← 选择一个话题开始对话
        </div>

        <div
            v-for="msg in messages"
            :key="msg.id || msg.tempId"
            class="chat"
            :class="msg.role === 'user' ? 'chat-end' : 'chat-start'"
        >
          <!-- AI 消息 -->
          <div v-if="msg.role === 'assistant'" class="chat-bubble bg-base-100 text-base-content border border-base-300">
            <details v-if="msg.thinking" class="mb-2">
              <summary class="cursor-pointer text-xs opacity-50 select-none">
                🧠 深度思考过程（点击展开）
              </summary>
              <div class="mt-1 p-2 rounded bg-base-200 text-xs whitespace-pre-wrap opacity-60">
                {{ msg.thinking }}
              </div>
            </details>
            <!-- 图片消息：支持预览和下载 -->
            <div v-if="msg.image" class="relative group">
              <img :src="'data:image/png;base64,' + msg.image"
                   class="rounded max-w-sm cursor-pointer"
                   alt="AI 生成的图片"
                   @click="previewImage = msg.image" />
              <div class="absolute top-2 right-2 opacity-0 group-hover:opacity-100 transition">
                <a :href="'data:image/png;base64,' + msg.image"
                   :download="'image-' + (msg.id || 'gen') + '.png'"
                   class="btn btn-xs btn-neutral">
                  下载
                </a>
              </div>
            </div>
            <!-- 文字消息 -->
            <div v-if="msg.content" class="prose prose-sm max-w-none" v-html="renderMarkdown(msg.content)"></div>
          </div>

          <!-- 用户消息 -->
          <div v-else class="chat-bubble bg-primary text-primary-content">
            <img v-if="msg.image" :src="'data:image/png;base64,' + msg.image"
                 class="rounded max-w-xs mb-2 cursor-pointer"
                 alt="上传的图片"
                 @click="previewImage = msg.image" />
            <div class="whitespace-pre-wrap">{{ msg.content }}</div>
          </div>
        </div>

        <!-- 流式响应 -->
        <div v-if="streamingThinking || streamingContent" class="chat chat-start">
          <div class="chat-bubble bg-base-100 text-base-content border border-base-300">
            <details v-if="streamingThinking" class="mb-2" open>
              <summary class="cursor-pointer text-xs opacity-50 select-none">
                🧠 正在思考...
              </summary>
              <div class="mt-1 p-2 rounded bg-base-200 text-xs whitespace-pre-wrap opacity-60">
                {{ streamingThinking }}<span class="animate-pulse">▊</span>
              </div>
            </details>
            <div v-if="streamingContent" class="prose prose-sm max-w-none" v-html="renderMarkdown(streamingContent)">
            </div>
            <span v-if="streamingContent" class="animate-pulse">▊</span>
          </div>
        </div>
      </div>

      <!-- 图片预览遮罩 -->
      <div v-if="previewImage" class="fixed inset-0 z-50 bg-black/70 flex items-center justify-center"
           @click="previewImage = null">
        <img :src="'data:image/png;base64,' + previewImage" class="max-w-4xl max-h-[90vh] rounded shadow-lg" />
      </div>

      <!-- 上传图片预览 -->
      <div v-if="uploadedImage" class="px-4 pt-2">
        <div class="inline-flex items-center gap-2 p-2 rounded border border-base-300 bg-base-100">
          <img :src="'data:image/png;base64,' + uploadedImage"
               class="w-16 h-16 rounded object-cover cursor-pointer"
               @click="previewImage = uploadedImage" />
          <button class="btn btn-ghost btn-xs" @click="uploadedImage = null">✕</button>
        </div>
      </div>

      <!-- 输入区域 -->
      <div class="p-4 border-t border-base-300 bg-base-100">
        <form @submit.prevent="handleSend" class="card border border-base-300 bg-base-100">
          <textarea
              v-model="inputText"
              placeholder="输入消息..."
              rows="3"
              class="w-full p-3 resize-none bg-transparent outline-none leading-normal"
              :disabled="!currentTopicId || isSending"
              @keydown.enter.exact.prevent="handleSend"
          ></textarea>
          <div class="flex justify-between items-center px-3 py-2 border-t border-base-200">
            <div class="flex gap-2">
              <button
                  type="button"
                  class="btn btn-sm"
                  :class="mode === 'thinking' ? 'btn-primary' : 'btn-dash'"
                  :disabled="!currentTopicId"
                  @click="toggleMode('thinking')"
              >
                深度思考
              </button>
              <button
                  type="button"
                  class="btn btn-sm"
                  :class="mode === 'image' ? 'btn-primary' : 'btn-dash'"
                  :disabled="!currentTopicId"
                  @click="toggleMode('image')"
              >
                生成图片
              </button>
              <input ref="fileInputRef" type="file" accept="image/*" class="hidden"
                     @change="handleFileUpload" />
              <button
                  type="button"
                  class="btn btn-sm btn-dash"
                  :disabled="!currentTopicId || isSending"
                  @click="fileInputRef?.click()"
              >
                上传图片
              </button>
            </div>
            <button
                type="submit"
                class="btn btn-sm btn-primary"
                :disabled="!currentTopicId || !inputText.trim() || isSending"
            >
              <span v-if="isSending" class="loading loading-spinner loading-xs"></span>
              <span v-else>发送</span>
            </button>
          </div>
        </form>
      </div>
    </main>
  </div>
</template>

<script setup lang="ts">
import { ref, nextTick, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { marked } from 'marked'
import { markedHighlight } from 'marked-highlight'
import hljs from 'highlight.js'
import 'highlight.js/styles/github.css'
import { useAuthStore } from '../stores/auth'
import { useSSE } from '../composables/useSSE'
import {
  listTopicsApi,
  createTopicApi,
  updateTopicApi,
  deleteTopicApi,
  listMessagesApi,
  type Topic,
} from '../api/topic'
import { CHAT_URL, IMAGE_GENERATE_URL } from '../api/chat'

const router = useRouter()
const authStore = useAuthStore()
const { fetchSSE } = useSSE()

// 话题相关
const topics = ref<Topic[]>([])
const currentTopicId = ref<number | null>(null)
const currentTopic = ref<Topic | null>(null)
const editingTopicId = ref<number | null>(null)
const editingTitle = ref('')

// 消息相关
interface DisplayMessage {
  id?: number
  tempId?: string
  role: 'user' | 'assistant'
  content: string
  thinking?: string | null
  image?: string | null
}
const messages = ref<DisplayMessage[]>([])
const inputText = ref('')
const isSending = ref(false)
const streamingContent = ref('')
const streamingThinking = ref('')
const messageListRef = ref<HTMLElement>()

// 模式：普通聊天 / 深度思考 / 生成图片（互斥）
const mode = ref<'chat' | 'thinking' | 'image'>('chat')

// 图片相关
const uploadedImage = ref<string | null>(null)
const previewImage = ref<string | null>(null)
const fileInputRef = ref<HTMLInputElement>()

// --- Markdown 配置 ---

marked.use(markedHighlight({
  langPrefix: 'hljs language-',
  highlight(code, lang) {
    if (lang && hljs.getLanguage(lang)) {
      return hljs.highlight(code, { language: lang }).value
    }
    return hljs.highlightAuto(code).value
  },
}))

function renderMarkdown(content: string): string {
  return marked.parse(content) as string
}

// --- 模式切换 ---

function toggleMode(target: 'thinking' | 'image') {
  mode.value = mode.value === target ? 'chat' : target
}

// --- 话题操作 ---

async function loadTopics() {
  const { data } = await listTopicsApi()
  topics.value = data
}

async function createTopic() {
  const { data } = await createTopicApi('新对话')
  topics.value.unshift(data)
  selectTopic(data)
}

async function selectTopic(topic: Topic) {
  currentTopicId.value = topic.id
  currentTopic.value = topic

  const { data } = await listMessagesApi(topic.id)
  messages.value = data.map((m) => ({
    id: m.id,
    role: m.role,
    content: m.content,
    thinking: m.thinking,
    image: m.image,
  }))

  await nextTick()
  scrollToBottom()
}

function startEdit(topic: Topic) {
  editingTopicId.value = topic.id
  editingTitle.value = topic.title
}

async function confirmEdit(topic: Topic) {
  if (editingTopicId.value === null) return
  editingTopicId.value = null

  const newTitle = editingTitle.value.trim()
  if (!newTitle || newTitle === topic.title) return

  const { data } = await updateTopicApi(topic.id, newTitle)
  const index = topics.value.findIndex((t) => t.id === topic.id)
  if (index !== -1) topics.value[index] = data
  if (currentTopicId.value === topic.id) currentTopic.value = data
}

function cancelEdit() {
  editingTopicId.value = null
}

async function deleteTopic(topicId: number) {
  await deleteTopicApi(topicId)
  topics.value = topics.value.filter((t) => t.id !== topicId)

  if (currentTopicId.value === topicId) {
    currentTopicId.value = null
    currentTopic.value = null
    messages.value = []
  }
}

// --- 统一发送入口 ---

function handleSend() {
  if (mode.value === 'image') {
    sendImageGenerate()
  } else {
    sendChat()
  }
}

// 文字聊天 / 图像分析
async function sendChat() {
  const content = inputText.value.trim()
  if (!content || !currentTopicId.value || isSending.value) return

  inputText.value = ''
  isSending.value = true

  const currentImage = uploadedImage.value
  uploadedImage.value = null

  messages.value.push({
    tempId: Date.now().toString(),
    role: 'user',
    content,
    image: currentImage,
  })

  await nextTick()
  scrollToBottom()

  streamingContent.value = ''
  streamingThinking.value = ''

  await fetchSSE(
      CHAT_URL,
      {
        topicId: currentTopicId.value,
        content,
        thinking: mode.value === 'thinking',
        image: currentImage,
      },
      (text) => {
        streamingThinking.value += text
        scrollToBottom()
      },
      (text) => {
        streamingContent.value += text
        scrollToBottom()
      },
      () => {
        messages.value.push({
          tempId: Date.now().toString(),
          role: 'assistant',
          content: streamingContent.value,
          thinking: streamingThinking.value || null,
        })
        streamingContent.value = ''
        streamingThinking.value = ''
        isSending.value = false
      },
      (error) => {
        console.error('聊天出错:', error)
        streamingContent.value = ''
        streamingThinking.value = ''
        isSending.value = false
      },
  )
}

// 图片生成
async function sendImageGenerate() {
  const prompt = inputText.value.trim()
  if (!prompt || !currentTopicId.value || isSending.value) return

  inputText.value = ''
  isSending.value = true

  messages.value.push({
    tempId: Date.now().toString(),
    role: 'user',
    content: prompt,
  })

  await nextTick()
  scrollToBottom()

  streamingContent.value = ''

  await fetchSSE(
      IMAGE_GENERATE_URL,
      { topicId: currentTopicId.value, prompt },
      () => {},
      (text) => {
        streamingContent.value += text
        scrollToBottom()
      },
      () => {
        streamingContent.value = ''
        isSending.value = false
        if (currentTopic.value) selectTopic(currentTopic.value)
      },
      (error) => {
        console.error('图片生成失败:', error)
        streamingContent.value = ''
        isSending.value = false
      },
  )
}

// --- 图片操作 ---

function handleFileUpload(event: Event) {
  const file = (event.target as HTMLInputElement).files?.[0]
  if (!file) return

  const reader = new FileReader()
  reader.onload = () => {
    const result = reader.result as string
    uploadedImage.value = result.split(',')[1]
  }
  reader.readAsDataURL(file)

  if (fileInputRef.value) fileInputRef.value.value = ''
}

function scrollToBottom() {
  nextTick(() => {
    if (messageListRef.value) {
      messageListRef.value.scrollTop = messageListRef.value.scrollHeight
    }
  })
}

function handleLogout() {
  authStore.logout()
  router.push('/login')
}

onMounted(() => {
  loadTopics()
})
</script>