const assert = require('node:assert/strict')
const fs = require('node:fs')
const path = require('node:path')
const { test } = require('node:test')
const { runInNewContext } = require('node:vm')
const ts = require('typescript')

const file = path.join(__dirname, '../src/api/request.ts')
const { outputText } = ts.transpileModule(fs.readFileSync(file, 'utf8'), {
  compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2020, esModuleInterop: true }
})

function loadRequest(handleRequest) {
  let token = ''
  let loginCount = 0
  const taro = {
    getStorageSync: () => token,
    setStorageSync: (_, value) => { token = value },
    login: async () => ({ code: `code-${++loginCount}` }),
    request: handleRequest
  }
  const exports = {}
  runInNewContext(outputText, {
    exports,
    require: name => {
      assert.equal(name, '@tarojs/taro')
      return taro
    }
  }, { filename: file })
  return { request: exports.request, loginCount: () => loginCount }
}

const unauthorized = { statusCode: 401 }
const success = data => ({ statusCode: 200, data: { code: 0, data } })

test('parallel unauthorized requests share one login', async () => {
  const { request, loginCount } = loadRequest(async ({ url, header }) => {
    if (url.endsWith('/api/auth/login')) return success({ token: 'fresh' })
    return header.Authorization === 'Bearer fresh' ? success(new URL(url).pathname) : unauthorized
  })

  const results = await Promise.all([request({ url: '/api/a' }), request({ url: '/api/b' })])
  assert.equal(loginCount(), 1)
  assert.deepEqual(results, ['/api/a', '/api/b'])
})

test('a late unauthorized response reuses the refreshed token', async () => {
  let sendLateResponse
  const lateResponse = new Promise(resolve => { sendLateResponse = resolve })
  const { request, loginCount } = loadRequest(async ({ url, header }) => {
    if (url.endsWith('/api/auth/login')) return success({ token: 'fresh' })
    if (header.Authorization === 'Bearer fresh') return success(url)
    return url.endsWith('/slow') ? lateResponse : unauthorized
  })

  const slow = request({ url: '/slow' })
  await request({ url: '/fast' })
  sendLateResponse(unauthorized)
  await slow
  assert.equal(loginCount(), 1)
})

test('an empty response becomes a request error', async () => {
  const { request } = loadRequest(async () => ({ statusCode: 200, data: null }))
  await assert.rejects(request({ url: '/api/bad' }), /请求失败/)
})
