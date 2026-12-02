import Taro from '@tarojs/taro'

/**
 * 后端接口地址。
 * - 微信开发者工具：本地后端地址即可（需在开发者工具详情中勾选"不校验合法域名"）。
 * - 真机调试：改为电脑的局域网 IP，如 http://192.168.1.100:8080。
 */
export const BASE_URL = 'http://localhost:8080'

export const TOKEN_KEY = 'cash_token'

let pendingLogin: Promise<void> | undefined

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

export function errorMessage(error: unknown, fallback: string): string {
  if (error instanceof Error && error.message) return error.message
  if (error && typeof error === 'object' && 'errMsg' in error && typeof error.errMsg === 'string') {
    return error.errMsg || fallback
  }
  return fallback
}

/** 微信登录：code 换 token */
export function wxLogin(): Promise<void> {
  pendingLogin ??= login().finally(() => { pendingLogin = undefined })
  return pendingLogin
}

async function login(): Promise<void> {
  // H5 调试环境无 wx.login，降级用占位 code（后端开发模拟模式不校验 code 内容）
  let code = 'h5-mock-code'
  try {
    const res = await Taro.login()
    if (res && res.code) code = res.code
  } catch (_) {
    // H5 端不支持 Taro.login
  }
  const res = await Taro.request({
    url: `${BASE_URL}/api/auth/login`,
    method: 'POST',
    data: { code },
    header: { 'content-type': 'application/json' }
  })
  const body = res.data as ApiResult<{ token: string }> | null | undefined
  if (res.statusCode !== 200 || body?.code !== 0 || !body.data?.token) {
    throw new Error(body?.msg || '登录失败')
  }
  setToken(body.data.token)
}

/** 带鉴权的请求，401 时自动重新登录并重试一次 */
export async function request<T>(options: {
  url: string
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE'
  data?: object
}): Promise<T> {
  const doReq = (token: string) =>
    Taro.request({
      url: `${BASE_URL}${options.url}`,
      method: options.method || 'GET',
      data: options.data,
      header: {
        'content-type': 'application/json',
        ...(token ? { Authorization: `Bearer ${token}` } : {})
      }
    })

  const token = getToken()
  let res = await doReq(token)
  if (res.statusCode === 401) {
    const currentToken = getToken()
    if (!currentToken || currentToken === token) {
      await wxLogin()
    }
    res = await doReq(getToken())
  }
  const body = res.data as ApiResult<T> | null | undefined
  if (res.statusCode !== 200 || body?.code !== 0) {
    throw new Error(body?.msg || `请求失败(${res.statusCode})`)
  }
  return body.data
}
