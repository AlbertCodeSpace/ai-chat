import api from './index'

export interface Topic {
    id: number
    userId: number
    title: string
    createdAt: string
}

export interface Message {
    id: number
    topicId: number
    role: 'user' | 'assistant'
    content: string
    thinking: string | null
    image: string | null
    createdAt: string
}

export function listTopicsApi() {
    return api.get<Topic[]>('/topics')
}

export function createTopicApi(title: string) {
    return api.post<Topic>('/topics', { title })
}

export function updateTopicApi(topicId: number, title: string) {
    return api.put<Topic>(`/topics/${topicId}`, { title })
}

export function deleteTopicApi(topicId: number) {
    return api.delete(`/topics/${topicId}`)
}

export function listMessagesApi(topicId: number) {
    return api.get<Message[]>(`/topics/${topicId}/messages`)
}