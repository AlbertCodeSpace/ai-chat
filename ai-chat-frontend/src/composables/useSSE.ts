interface ChatChunk {
    type: 'thinking' | 'content'
    text: string
}

export function useSSE() {
    async function fetchSSE(
        url: string,
        body: object,
        onThinking: (text: string) => void,
        onContent: (text: string) => void,
        onDone?: () => void,
        onError?: (error: Error) => void,
    ) {
        const token = localStorage.getItem('token')

        try {
            const response = await fetch(url, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    ...(token ? { Authorization: `Bearer ${token}` } : {}),
                },
                body: JSON.stringify(body),
            })

            if (!response.ok) {
                throw new Error(`HTTP ${response.status}`)
            }

            const reader = response.body?.getReader()
            if (!reader) throw new Error('无法读取响应流')

            const decoder = new TextDecoder()

            while (true) {
                const { done, value } = await reader.read()
                if (done) break

                const text = decoder.decode(value, { stream: true })

                // 解析 SSE 格式：data:{"type":"thinking"|"content","text":"..."}\n\n
                const lines = text.split('\n')
                for (const line of lines) {
                    if (line.startsWith('data:')) {
                        const data = line.slice(5).trim()
                        if (!data) continue

                        try {
                            const chunk: ChatChunk = JSON.parse(data)
                            if (chunk.type === 'thinking') {
                                onThinking(chunk.text)
                            } else if (chunk.type === 'content') {
                                onContent(chunk.text)
                            }
                        } catch {
                            // 非 JSON 格式的 data，作为普通内容处理
                            onContent(data)
                        }
                    }
                }
            }

            onDone?.()
        } catch (error) {
            onError?.(error as Error)
        }
    }

    return { fetchSSE }
}