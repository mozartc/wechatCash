import { View, Text, Input, Picker, Button } from '@tarojs/components'
import Taro, { useRouter, useDidShow, usePullDownRefresh } from '@tarojs/taro'
import { useCallback, useState } from 'react'
import { api, AccountVo, RecordVo } from '../../api'
import { errorMessage } from '../../api/request'
import LineChart from '../../components/LineChart'
import { formatChange, formatMoney, todayStr, typeMeta } from '../../utils/format'
import './index.scss'

export default function AccountDetail() {
  const router = useRouter()
  const accountId = router.params.id || ''

  const [account, setAccount] = useState<AccountVo | null>(null)
  const [records, setRecords] = useState<RecordVo[]>([])

  // 录入表单
  const [balance, setBalance] = useState('')
  const [date, setDate] = useState(todayStr)
  const [remark, setRemark] = useState('')
  const [saving, setSaving] = useState(false)

  const load = useCallback(async () => {
    if (!accountId) return
    try {
      const [a, r] = await Promise.all([
        api.getAccount(accountId),
        api.listRecords(accountId)
      ])
      setAccount(a)
      setRecords(r)
      Taro.setNavigationBarTitle({ title: a.name })
    } catch (e) {
      Taro.showToast({ title: errorMessage(e, '加载失败'), icon: 'none' })
    } finally {
      Taro.stopPullDownRefresh()
    }
  }, [accountId])

  useDidShow(() => {
    load()
  })

  usePullDownRefresh(() => {
    load()
  })

  const submit = async () => {
    const amount = Number(balance)
    if (balance.trim() === '' || !Number.isFinite(amount)) {
      Taro.showToast({ title: '请输入正确的余额', icon: 'none' })
      return
    }
    setSaving(true)
    try {
      await api.addRecord(accountId, {
        balance: amount,
        recordDate: date,
        remark: remark.trim()
      })
      Taro.showToast({ title: '已记录', icon: 'success' })
      setBalance('')
      setRemark('')
      setDate(todayStr())
      load()
    } catch (e) {
      Taro.showToast({ title: errorMessage(e, '保存失败'), icon: 'none' })
    } finally {
      setSaving(false)
    }
  }

  const removeRecord = (r: RecordVo) => {
    Taro.showModal({
      title: '删除记录',
      content: `删除 ${r.recordDate} 的余额 ${formatMoney(r.balance, true)} 吗？`,
      confirmColor: '#D4585D',
      success: res => {
        if (res.confirm) {
          api.deleteRecord(r.id).then(load).catch(e =>
            Taro.showToast({ title: errorMessage(e, '删除失败'), icon: 'none' })
          )
        }
      }
    })
  }

  const goEdit = () =>
    Taro.navigateTo({ url: `/pages/account-edit/index?id=${accountId}` })

  const meta = account ? typeMeta(account.type) : typeMeta('other')
  // 趋势：取最近 30 条，反转为时间正序
  const trendValues = records.slice(0, 30).reverse().map(r => r.balance)
  const last = records[0]

  return (
    <View className='page-detail'>
      {/* 账户信息卡 */}
      <View className='info-card' style={{ background: `linear-gradient(135deg, ${meta.color}, ${meta.color}CC)` }}>
        <View className='info-top'>
          <View className='info-icon'>
            <Text>{meta.icon}</Text>
          </View>
          <View className='info-basic'>
            <Text className='info-name'>{account?.name || ''}</Text>
            <Text className='info-sub'>
              {meta.label}{account?.institution ? ` · ${account.institution}` : ''}
              {account?.status === 0 ? ' · 已归档' : ''}
            </Text>
          </View>
          <Text className='info-edit' onClick={goEdit}>编辑</Text>
        </View>
        <Text className='info-amount'>
          {last ? formatMoney(last.balance, true) : '未录入余额'}
        </Text>
        <Text className='info-date'>
          {last ? `更新于 ${last.recordDate}` : '开始记录你的第一笔余额'}
        </Text>
        <View className='info-chart'>
          <LineChart values={trendValues} height={110} />
        </View>
      </View>

      {/* 录入余额 */}
      <View className='entry-card'>
        <Text className='entry-title'>录入余额</Text>
        <Text className='entry-tip'>同一天重复录入会自动覆盖当天的记录</Text>
        <View className='entry-row'>
          <Input
            className='entry-balance'
            type='digit'
            value={balance}
            placeholder='0.00'
            onInput={e => setBalance(e.detail.value)}
          />
          <Picker mode='date' value={date} onChange={e => setDate(e.detail.value)}>
            <View className='entry-date'>{date}</View>
          </Picker>
        </View>
        <Input
          className='entry-remark'
          value={remark}
          maxlength={100}
          placeholder='备注（可选），如：工资到账'
          onInput={e => setRemark(e.detail.value)}
        />
        <Button className='entry-btn' loading={saving} disabled={saving} onClick={submit}>
          保存记录
        </Button>
      </View>

      {/* 记录列表 */}
      <View className='records'>
        <Text className='records-title'>余额记录（{records.length}）</Text>
        {records.length === 0 && (
          <View className='records-empty'>
            <Text>暂无记录，在上方录入第一笔余额</Text>
          </View>
        )}
        {records.map(r => (
          <View className='record-item' key={r.id} onLongPress={() => removeRecord(r)}>
            <View className='record-left'>
              <Text className='record-date'>{r.recordDate}</Text>
              {r.remark ? <Text className='record-remark'>{r.remark}</Text> : <Text className='record-remark record-remark-empty'>长按可删除</Text>}
            </View>
            <View className='record-right'>
              <Text className='record-balance'>{formatMoney(r.balance, true)}</Text>
              {r.change != null && Math.abs(r.change) >= 0.005 && (
                <Text className={r.change >= 0 ? 'up' : 'down'}>{formatChange(r.change)}</Text>
              )}
            </View>
          </View>
        ))}
      </View>
    </View>
  )
}
