// Authenticated SSE over fetch: native EventSource cannot carry our JWT header.
export function connectRoomEvents(roomId, token, handlers) {
  const controller = new AbortController()
  let timer, stopped = false, delay = 1000
  async function connect() {
    try {
      const response = await fetch('/api/collaboration/rooms/' + encodeURIComponent(roomId) + '/events', { headers: { Authorization: 'Bearer ' + token, Accept: 'text/event-stream' }, signal: controller.signal, cache: 'no-store' })
      if (!response.ok || !String(response.headers.get('content-type')).includes('text/event-stream')) throw new Error('实时连接暂不可用')
      handlers.status(true); delay = 1000
      const reader = response.body.getReader(), decoder = new TextDecoder()
      let pending = ''
      while (!stopped) {
        const { value, done } = await reader.read()
        if (done) break
        pending += decoder.decode(value, { stream: true }).replace(/\r/g, '')
        let split
        while ((split = pending.indexOf('\n\n')) >= 0) {
          const event = pending.slice(0, split); pending = pending.slice(split + 2)
          if (/^event:\s*(ready|changed)\s*$/m.test(event)) handlers.change()
        }
      }
    } catch (error) { if (stopped) return } finally { if (!stopped) { handlers.status(false); timer = setTimeout(connect, delay); delay = Math.min(delay * 2, 15000) } }
  }
  connect()
  return () => { stopped = true; clearTimeout(timer); controller.abort() }
}
