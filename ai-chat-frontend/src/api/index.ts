import axios from 'axios'

// 后端统一响应格式
interface ApiResponse<T = any> {
    code: number
    message: string
    data: T
}

const api = axios.create({
    baseURL: '/api',
    timeout: 30000,
})

// 请求拦截器：自动携带 JWT Token（后续实现登录后生效）
api.interceptors.request.use((config) => {
    const token = localStorage.getItem('token')
    if (token) {
        config.headers.Authorization = `Bearer ${token}`
    }
    return config
})

// 响应拦截器：自动拆包 ApiResponse
api.interceptors.response.use(
    (response) => {
        const apiResponse = response.data as ApiResponse
        if (apiResponse.code === 200) {
            // 成功：将 response.data 替换为实际数据，调用方直接拿到业务数据
            response.data = apiResponse.data
            return response
        }
        // 业务错误（code !== 200 但 HTTP 状态码为 200）
        return Promise.reject(new Error(apiResponse.message))
    },
    (error) => {
        if (error.response?.status === 401) {
            localStorage.removeItem('token')
            window.location.href = '/login'
        }
        // 尝试从 ApiResponse 中提取错误信息
        const message = error.response?.data?.message || error.message
        return Promise.reject(new Error(message))
    }
)

export default api