/**
 * 后端接口地址。
 * - 微信开发者工具：本地后端地址即可（需在开发者工具详情中勾选"不校验合法域名"）。
 * - 真机调试：改为电脑的局域网 IP，如 http://192.168.1.100:8080。
 */
export const BASE_URL = 'http://localhost:8080'

export const TOKEN_KEY = 'cash_token'

export interface ApiResult<T> {
  code: number
  msg: string
  data: T
}

export function getToken(): string {
  return Taro.getStorageSync(TOKEN_KEY) || ''
}

export function setToken(token: string) {
  Taro.setStorageSync(TOKEN_KEY, token)
}

/** 微信登录：code 换 token */
export async function wxLogin(): Promise<void> {
  const { code } = await Taro.login()
  const res = await Taro.request({
    url: `${BASE_URL}/api/auth/login`,
    method: 'POST',
    data: { code },
    header: { 'content-type': 'application/json' }
  })
  const body = res.data as ApiResult<{ token: string }>
  if (res.statusCode !== 200 || body.code !== 0) {
    throw new Error(body?.msg || '登录失败')
  }
  setToken(body.data.token)
}

/** 带鉴权的请求，401 时自动重新登录并重试一次 */
export async function request<T>(options: {
  url: string
  method?: keyof Taro.request.Option | 'GET' | 'POST' | 'PUT' | 'DELETE'
  data?: unknown
}): Promise<T> {
  const doReq = () =>
    Taro.request({
      url: `${BASE_URL}${options.url}`,
      method: (options.method || 'GET') as never,
      data: options.data as never,
      header: {
        'content-type': 'application/json',
        Authorization: `Bearer ${getToken()}`
      }
    })

  let res = await doReq()
  if (res.statusCode === 401) {
    await wxLogin()
    res = await doReq()
  }
  const body = res.data as ApiResult<T>
  if (res.statusCode !== 200 || body.code !== 0) {
    throw new Error(body?.msg || `请求失败(${res.statusCode})`)
  }
  return body.data
}
