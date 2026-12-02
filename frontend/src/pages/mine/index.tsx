import { View, Text, Button } from '@tarojs/components'
import Taro, { useDidShow } from '@tarojs/taro'
import { useState } from 'react'
import { api } from '../../api'
import { BASE_URL, errorMessage, getToken, setToken, wxLogin } from '../../api/request'
import './index.scss'

export default function Mine() {
  const [mockMode, setMockMode] = useState(true)
  const [logged, setLogged] = useState(false)
  const [busy, setBusy] = useState(false)

  useDidShow(() => {
    setLogged(!!getToken())
    api.ping().then(p => setMockMode(!!p.mockMode)).catch(() => setMockMode(true))
  })

  const login = async () => {
    setBusy(true)
    try {
      await wxLogin()
      setLogged(true)
      Taro.showToast({ title: '登录成功', icon: 'success' })
    } catch (e) {
      Taro.showToast({ title: errorMessage(e, '登录失败，请确认后端已启动'), icon: 'none' })
    } finally {
      setBusy(false)
    }
  }

  const logout = () => {
    setToken('')
    setLogged(false)
    Taro.showToast({ title: '已退出', icon: 'none' })
  }

  return (
    <View className='page-mine'>
      {/* 登录卡 */}
      <View className='user-card'>
        <View className='avatar'>
          <Text className='avatar-icon'>{logged ? '👤' : '🙅'}</Text>
        </View>
        <View className='user-info'>
          <Text className='user-name'>{logged ? '已登录' : '未登录'}</Text>
          <Text className='user-sub'>
            {logged ? '余额数据将保存在你的账户下' : '登录后即可同步你的账户资产数据'}
          </Text>
        </View>
        {!logged && (
          <Button className='login-btn' size='mini' loading={busy} disabled={busy} onClick={login}>
            微信一键登录
          </Button>
        )}
        {logged && (
          <Text className='logout' onClick={logout}>退出</Text>
        )}
      </View>

      {/* 模式提示 */}
      {mockMode && (
        <View className='notice'>
          <Text className='notice-title'>当前为开发模拟模式</Text>
          <Text className='notice-text'>
            后端未配置 AppID/Secret，登录使用固定测试用户，无需真实微信凭证。{'\n'}
            正式使用前，请在 backend/src/main/resources/application.yml 中填入 cash.wx.appid 与 cash.wx.secret。
          </Text>
        </View>
      )}

      {/* 信息 */}
      <View className='info-list'>
        <View className='info-item'>
          <Text className='info-label'>后端地址</Text>
          <Text className='info-value' userSelect>{BASE_URL}</Text>
        </View>
        <View className='info-item'>
          <Text className='info-label'>数据存储</Text>
          <Text className='info-value'>本地 CSV 文件（服务端 data/ 目录）</Text>
        </View>
        <View className='info-item'>
          <Text className='info-label'>版本</Text>
          <Text className='info-value'>资产管家 v1.0.0</Text>
        </View>
      </View>

      <Text className='footer'>资产管家 · 多账户余额管理</Text>
    </View>
  )
}
