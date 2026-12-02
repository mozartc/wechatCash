import { View, Text } from '@tarojs/components'
import Taro, { useDidShow, usePullDownRefresh } from '@tarojs/taro'
import { useCallback, useEffect, useState } from 'react'
import { api, AccountVo, SummaryVo } from '../../api'
import { errorMessage } from '../../api/request'
import LineChart from '../../components/LineChart'
import { formatChange, formatMoney, typeMeta } from '../../utils/format'
import './index.scss'

export default function Index() {
  const [summary, setSummary] = useState<SummaryVo | null>(null)
  const [accounts, setAccounts] = useState<AccountVo[]>([])
  const [loading, setLoading] = useState(true)

  const load = useCallback(async () => {
    try {
      const [s, a] = await Promise.all([api.summary(), api.listAccounts()])
      setSummary(s)
      setAccounts(a)
    } catch (e) {
      Taro.showToast({ title: errorMessage(e, '加载失败'), icon: 'none' })
    } finally {
      setLoading(false)
      Taro.stopPullDownRefresh()
    }
  }, [])

  useDidShow(() => {
    load()
  })

  usePullDownRefresh(() => {
    load()
  })

  useEffect(() => {
    if (loading) Taro.showLoading({ title: '加载中' })
    else Taro.hideLoading()
  }, [loading])

  const trend = summary?.trend || []
  const last = trend.length > 0 ? trend[trend.length - 1].total : 0
  const prev = trend.length > 1 ? trend[trend.length - 2].total : null
  const dayChange = prev === null ? null : Math.round((last - prev) * 100) / 100

  const active = accounts.filter(a => a.status === 1)
  const archived = accounts.filter(a => a.status === 0)

  const goAdd = () => Taro.navigateTo({ url: '/pages/account-edit/index' })
  const goDetail = (id: string) => Taro.navigateTo({ url: `/pages/account-detail/index?id=${id}` })

  return (
    <View className='page-index'>
      {/* 总资产卡 */}
      <View className='hero'>
        <Text className='hero-label'>总资产（{active.length} 个账户）</Text>
        <Text className='hero-amount'>{formatMoney(summary?.totalBalance, true)}</Text>
        <View className='hero-change'>
          {dayChange === null ? (
            <Text className='hero-change-none'>开始记账后显示每日变化</Text>
          ) : (
            <Text className={dayChange >= 0 ? 'up' : 'down'}>较昨日 {formatChange(dayChange)}</Text>
          )}
        </View>
        <View className='hero-chart'>
          <LineChart values={trend.map(t => t.total)} height={120} />
        </View>
      </View>

      {/* 分类汇总 */}
      {summary && summary.byType.length > 0 && (
        <View className='type-chips'>
          {summary.byType.map(t => {
            const meta = typeMeta(t.type)
            return (
              <View className='chip' key={t.type}>
                <Text className='chip-icon'>{meta.icon}</Text>
                <Text className='chip-name'>{meta.label}·{t.count}</Text>
                <Text className='chip-amount'>{formatMoney(t.amount, true)}</Text>
              </View>
            )
          })}
        </View>
      )}

      {/* 账户列表 */}
      <View className='section'>
        <Text className='section-title'>我的账户</Text>
        {active.length === 0 && (
          <View className='empty' onClick={goAdd}>
            <Text className='empty-icon'>💰</Text>
            <Text className='empty-text'>还没有账户，点击添加第一个账户</Text>
          </View>
        )}
        {active.map(a => (
          <View className='account-card' key={a.id} onClick={() => goDetail(a.id)}>
            <View className='account-icon' style={{ background: `${typeMeta(a.type).color}1A` }}>
              <Text>{typeMeta(a.type).icon}</Text>
            </View>
            <View className='account-info'>
              <Text className='account-name'>{a.name}</Text>
              <Text className='account-sub'>
                {typeMeta(a.type).label}
                {a.institution ? ` · ${a.institution}` : ''}
                {a.latestBalanceDate ? ` · ${a.latestBalanceDate}` : ''}
              </Text>
            </View>
            <View className='account-right'>
              <Text className='account-balance'>
                {a.latestBalance == null ? '未录入' : formatMoney(a.latestBalance, true)}
              </Text>
              {a.prevBalance != null && Math.abs(a.prevBalance) >= 0.005 && (
                <Text className={a.prevBalance >= 0 ? 'up' : 'down'}>
                  {formatChange(a.prevBalance)}
                </Text>
              )}
              <Text className='account-count'>{a.recordCount} 条记录</Text>
            </View>
          </View>
        ))}

        {/* 归档账户 */}
        {archived.length > 0 && (
          <View className='archived'>
            <Text className='archived-title'>已归档（{archived.length}）</Text>
            {archived.map(a => (
              <View className='account-card archived-item' key={a.id} onClick={() => goDetail(a.id)}>
                <View className='account-icon' style={{ background: '#F0F1F5' }}>
                  <Text>{typeMeta(a.type).icon}</Text>
                </View>
                <View className='account-info'>
                  <Text className='account-name archived-name'>{a.name}</Text>
                  <Text className='account-sub'>{typeMeta(a.type).label}</Text>
                </View>
                <Text className='account-balance archived-balance'>
                  {a.latestBalance == null ? '未录入' : formatMoney(a.latestBalance, true)}
                </Text>
              </View>
            ))}
          </View>
        )}
      </View>

      {/* 添加按钮 */}
      <View className='fab' onClick={goAdd}>
        <Text className='fab-icon'>＋</Text>
      </View>
    </View>
  )
}
