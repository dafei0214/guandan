import { useUserStore } from '@/store/user'

export function hasPerm(p) {
  if (!p) return true
  const perms = useUserStore().perms
  if (perms.includes('*:*:*')) return true
  return (Array.isArray(p) ? p : [p]).some(x => perms.includes(x))
}

/** v-perm="'gd:base:add'" 按钮级权限控制 */
export const permDirective = {
  mounted(el, binding) {
    if (!hasPerm(binding.value)) el.parentNode && el.parentNode.removeChild(el)
  }
}
