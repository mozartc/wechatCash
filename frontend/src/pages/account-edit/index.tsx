import { View, Text, Input, Textarea, Switch, Button } from '@tarojs/components'
import Taro, { useRouter, useDidShow } from '@tarojs/taro'
import { useState } from 'react'
import { api } from '../../api'
import { errorMessage } from '../../api/request'
import { TYPE_KEYS, typeMeta } from '../../utils/format'
import './index.scss'

export default function AccountEdit() {
  const router = useRouter()
  const editId = router.params.id
  const isEdit = !!editId

  const [name, setName] = useState('')
  const [type, setType] = useState('bank')
  const [institution, setInstitution] = useState('')
  const [remark, setRemark] = useState('')
  const [initBalance, setInitBalance] = useState('')
  const [archived, setArchived] = useState(false)
  const [saving, setSaving] = useState(false)

  useDidShow(() => {
    if (isEdit && editId) {
      Taro.setNavigationBarTitle({ title: '编辑账户' })
      api.getAccount(editId).then(a => {
        setName(a.name)
        setType(a.type)
        setInstitution(a.institution || '')
        setRemark(a.remark || '')
        setArchived(a.status === 0)
      }).catch((e: unknown) => Taro.showToast({ title: errorMessage(e, '加载失败'), icon: 'none' }))
    }
  })

  const save = async () => {
    if (!name.trim()) {
      Taro.showToast({ title: '请输入账户名称', icon: 'none' })
      return
    }
    const initialBalance = initBalance.trim() === '' ? null : Number(initBalance)
    if (!editId && initialBalance !== null && !Number.isFinite(initialBalance)) {
      Taro.showToast({ title: '请输入正确的期初余额', icon: 'none' })
      return
    }
    setSaving(true)
    try {
      if (editId) {
        await api.updateAccount(editId, {
          name: name.trim(),
          type,
          institution: institution.trim(),
          remark: remark.trim(),
          status: archived ? 0 : 1
        })
      } else {
        await api.createAccount({
          name: name.trim(),
          type,
          institution: institution.trim(),
          remark: remark.trim(),
          initBalance: initialBalance
        })
      }
      Taro.showToast({ title: isEdit ? '已保存' : '已添加', icon: 'success' })
      setTimeout(() => Taro.navigateBack(), 600)
    } catch (e) {
      Taro.showToast({ title: errorMessage(e, '保存失败'), icon: 'none' })
    } finally {
      setSaving(false)
    }
  }

  const removeAccount = () => {
    Taro.showModal({
      title: '删除账户',
      content: `确定删除「${name}」吗？其余额记录也会一并删除，不可恢复。`,
      confirmColor: '#D4585D',
      success: res => {
        if (res.confirm && editId) {
          api.deleteAccount(editId).then(() => {
            Taro.showToast({ title: '已删除', icon: 'success' })
            setTimeout(() => Taro.navigateBack(), 600)
          }).catch((e: unknown) => Taro.showToast({ title: errorMessage(e, '删除失败'), icon: 'none' }))
        }
      }
    })
  }

  return (
    <View className='page-edit'>
      <View className='form-card'>
        <View className='form-item'>
          <Text className='form-label'>账户名称 *</Text>
          <Input
            className='form-input'
            value={name}
            maxlength={30}
            placeholder='如：招行储蓄卡、沪深300基金'
            onInput={e => setName(e.detail.value)}
          />
        </View>

        <View className='form-item'>
          <Text className='form-label'>账户类型</Text>
          <View className='type-grid'>
            {TYPE_KEYS.map(k => {
              const m = typeMeta(k)
              const on = type === k
              return (
                <View
                  className={`type-item ${on ? 'type-on' : ''}`}
                  key={k}
                  onClick={() => setType(k)}
                  style={on ? { borderColor: m.color, background: `${m.color}14` } : {}}
                >
                  <Text className='type-item-icon'>{m.icon}</Text>
                  <Text className='type-item-label'>{m.label}</Text>
                </View>
              )
            })}
          </View>
        </View>

        <View className='form-item'>
          <Text className='form-label'>机构（可选）</Text>
          <Input
            className='form-input'
            value={institution}
            maxlength={30}
            placeholder='如：招商银行、天弘基金'
            onInput={e => setInstitution(e.detail.value)}
          />
        </View>

        {!isEdit && (
          <View className='form-item'>
            <Text className='form-label'>期初余额（可选）</Text>
            <Input
              className='form-input'
              type='digit'
              value={initBalance}
              placeholder='录入当前余额，作为第一条记录'
              onInput={e => setInitBalance(e.detail.value)}
            />
          </View>
        )}

        <View className='form-item'>
          <Text className='form-label'>备注（可选）</Text>
          <Textarea
            className='form-textarea'
            value={remark}
            maxlength={100}
            placeholder='随便写点什么'
            onInput={e => setRemark(e.detail.value)}
          />
        </View>

        {isEdit && (
          <View className='form-item form-switch'>
            <View>
              <Text className='form-label'>归档账户</Text>
              <Text className='form-tip'>归档后不计入总资产，可在总览页找到</Text>
            </View>
            <Switch checked={archived} color='#4F6EF7' onChange={e => setArchived(e.detail.value)} />
          </View>
        )}
      </View>

      <Button className='save-btn' loading={saving} onClick={save} disabled={saving}>
        {isEdit ? '保存修改' : '添加账户'}
      </Button>

      {isEdit && (
        <Button className='del-btn' onClick={removeAccount}>删除账户</Button>
      )}
    </View>
  )
}
