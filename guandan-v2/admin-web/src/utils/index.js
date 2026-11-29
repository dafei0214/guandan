import dayjs from 'dayjs'
export const fmtTime = (v, f = 'YYYY-MM-DD HH:mm:ss') => (v ? dayjs(v).format(f) : '')
export const fmtMoney = v => (v === null || v === undefined ? '' : '¥' + Number(v).toFixed(2))
export const imgUrl = v => (!v ? '' : v.startsWith('http') || v.startsWith('/') ? v : '/' + v)
