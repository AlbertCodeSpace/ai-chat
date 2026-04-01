<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import type { AuthResponse } from '../api/auth'

const router = useRouter()
const authStore = useAuthStore()

const username = ref('')
const password = ref('')
const confirmPassword = ref('')
const loading = ref(false)
const error = ref('')

// 注册成功后暂存响应数据，等用户确认后再登录
const showSuccessModal = ref(false)
const pendingAuth = ref<AuthResponse | null>(null)

async function handleRegister() {
  error.value = ''

  if (password.value !== confirmPassword.value) {
    error.value = '两次输入的密码不一致'
    return
  }

  if (password.value.length < 6) {
    error.value = '密码长度至少 6 位'
    return
  }

  loading.value = true
  try {
    const data = await authStore.register(username.value, password.value)
    // 注册成功，弹窗确认
    pendingAuth.value = data
    showSuccessModal.value = true
  } catch (e: any) {
    error.value = e instanceof Error ? e.message : '注册失败'
  } finally {
    loading.value = false
  }
}

function confirmAndLogin() {
  if (pendingAuth.value) {
    // 用户确认后，写入凭证并跳转
    authStore.setAuth(pendingAuth.value.token, pendingAuth.value.username)
    router.push('/')
  }
}

function goToLogin() {
  router.push('/login')
}
</script>
<template>
  <div class="min-h-screen flex items-center justify-center bg-base-200">
    <div class="card bg-base-100 w-96 shadow-xl">
      <div class="card-body">
        <h2 class="card-title justify-center text-2xl mb-4">创建账号</h2>

        <div v-if="error" class="alert alert-error mb-4">
          <span>{{ error }}</span>
        </div>

        <form @submit.prevent="handleRegister">
          <div class="form-control mb-4">
            <label class="label">
              <span class="label-text">用户名</span>
            </label>
            <input
                v-model="username"
                type="text"
                placeholder="请输入用户名"
                class="input input-bordered w-full"
                required
            />
          </div>

          <div class="form-control mb-4">
            <label class="label">
              <span class="label-text">密码</span>
            </label>
            <input
                v-model="password"
                type="password"
                placeholder="请输入密码"
                class="input input-bordered w-full"
                required
            />
          </div>

          <div class="form-control mb-6">
            <label class="label">
              <span class="label-text">确认密码</span>
            </label>
            <input
                v-model="confirmPassword"
                type="password"
                placeholder="请再次输入密码"
                class="input input-bordered w-full"
                required
            />
          </div>

          <button
              type="submit"
              class="btn btn-primary w-full"
              :disabled="loading"
          >
            <span v-if="loading" class="loading loading-spinner loading-sm"></span>
            注册
          </button>
        </form>

        <div class="divider">或</div>

        <button class="btn btn-outline w-full" @click="goToLogin">
          已有账号？去登录
        </button>
      </div>
    </div>

    <!-- 注册成功确认弹窗 -->
    <dialog :class="['modal', { 'modal-open': showSuccessModal }]">
      <div class="modal-box">
        <h3 class="text-lg font-bold">注册成功</h3>
        <p class="py-4">
          账号 <span class="font-semibold text-primary">{{ pendingAuth?.username }}</span> 已创建成功，点击确认自动登录。
        </p>
        <div class="modal-action">
          <button class="btn btn-primary" @click="confirmAndLogin">
            确认登录
          </button>
        </div>
      </div>
    </dialog>
  </div>
</template>