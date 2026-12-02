/** 账户类型元信息 */
export const TYPE_META: Record<string, { label: string; icon: string; color: string }> = {
  bank: { label: '银行', icon: '🏦', color: '#4F6EF7' },
  alipay: { label: '支付宝', icon: '💙', color: '#1677FF' },
  wechat: { label: '微信', icon: '💚', color: '#07C160' },
  fund: { label: '基金', icon: '📈', color: '#E8A33D' },
  stock: { label: '股票', icon: '📊', color: '#D4585D' },
  other: { label: '其他', icon: '👛', color: '#9AA0AE' }
}

export const TYPE_KEYS = Object.keys(TYPE_META)

export function typeMeta(type: string) {
  return TYPE_META[type] || TYPE_META.other
}

/** 金额格式化：千分位 + 2 位小数，如 61,234.50 */
export function formatMoney(n: number | null | undefined, withSymbol = false): string {
  if (n === null || n === undefined || isNaN(n)) return withSymbol ? '¥--' : '--'
  const s = Math.abs(n)
    .toFixed(2)
    .replace(/\B(?=(\d{3})+(?!\d))/g, ',')
  return `${n < 0 ? '-' : ''}${withSymbol ? '¥' : ''}${s}`
}

/** 涨跌格式化：+1,200.00 / -300.00 */
export function formatChange(n: number | null | undefined): string {
  if (n === null || n === undefined || isNaN(n)) return ''
  const s = formatMoney(Math.abs(n))
  if (Math.abs(n) < 0.005) return '0.00'
  return `${n > 0 ? '+' : '-'}${s}`
}

/** 今天 yyyy-MM-dd */
export function todayStr(): string {
  const d = new Date()
  const p = (x: number) => String(x).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`
}

/** yyyy-MM-dd → M月d日 */
export function shortDate(dateStr: string): string {
  const [, m, d] = dateStr.split('-')
  return `${Number(m)}月${Number(d)}日`
}
