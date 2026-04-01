import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { loginApi, registerApi } from '../api/auth'

export const useAuthStore = defineStore('auth', () => {
    const token = ref(localStorage.getItem('token') || '')
    const username = ref(localStorage.getItem('username') || '')

    const isLoggedIn = computed(() => !!token.value)

    /** 登录：调用接口并写入凭证 */
    async function login(user: string, pass: string) {
        const { data } = await loginApi(user, pass)
        setAuth(data.token, data.username)
    }

    /** 注册：只调用接口，不自动登录（由调用方决定时机） */
    async function register(user: string, pass: string) {
        const { data } = await registerApi(user, pass)
        return data
    }

    /** 写入凭证（注册确认后或其他场景使用） */
    function setAuth(t: string, u: string) {
        token.value = t
        username.value = u
        localStorage.setItem('token', t)
        localStorage.setItem('username', u)
    }

    function logout() {
        token.value = ''
        username.value = ''
        localStorage.removeItem('token')
        localStorage.removeItem('username')
    }

    return { token, username, isLoggedIn, login, register, setAuth, logout }
})