import { showFailToast, showSuccessToast } from 'vant'

/**
 * 兼容 HTTPS (navigator.clipboard) 与 HTTP 非安全上下文 (textarea + execCommand) 的剪贴板复制工具。
 * 失败时给出真实提示，避免假成功提示。
 */
export async function copyText(text, successMsg = '已复制') {
  const val = String(text ?? '')
  if (!val) return false
  try {
    if (navigator.clipboard && window.isSecureContext) {
      await navigator.clipboard.writeText(val)
    } else {
      const ta = document.createElement('textarea')
      ta.value = val
      ta.setAttribute('readonly', '')
      ta.style.position = 'fixed'
      ta.style.top = '-9999px'
      ta.style.opacity = '0'
      document.body.appendChild(ta)
      ta.focus()
      ta.select()
      const ok = document.execCommand('copy')
      document.body.removeChild(ta)
      if (!ok) throw new Error('execCommand copy returned false')
    }
    if (successMsg) showSuccessToast(successMsg)
    return true
  } catch {
    showFailToast('复制失败，请长按手动复制')
    return false
  }
}
