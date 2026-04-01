import api from './index'

export interface AuthResponse {
    token: string
    username: string
}

export function loginApi(username: string, password: string) {
    return api.post<AuthResponse>('/auth/login', { username, password })
}

export function registerApi(username: string, password: string) {
    return api.post<AuthResponse>('/auth/register', { username, password })
}