import { request } from './request'

export interface AccountVo {
  id: string
  name: string
  type: string
  institution?: string | null
  remark?: string | null
  status: number
  createdAt: string
  updatedAt: string
  latestBalance?: number | null
  latestBalanceDate?: string | null
  /** 最新余额减去上一条余额。 */
  prevBalance?: number | null
  recordCount: number
}

export interface RecordVo {
  id: string
  accountId: string
  balance: number
  recordDate: string
  remark?: string | null
  createdAt: string
  change?: number | null
}

export interface TypeSummary {
  type: string
  amount: number
  count: number
}

export interface TrendPoint {
  date: string
  total: number
}

export interface SummaryVo {
  totalBalance: number
  activeAccounts: number
  archivedAccounts: number
  byType: TypeSummary[]
  trend: TrendPoint[]
}

export const api = {
  ping(): Promise<{ status: string; mockMode: boolean }> {
    return request({ url: '/api/ping' })
  },

  summary(): Promise<SummaryVo> {
    return request({ url: '/api/summary' })
  },

  listAccounts(): Promise<AccountVo[]> {
    return request({ url: '/api/accounts' })
  },

  getAccount(id: string): Promise<AccountVo> {
    return request({ url: `/api/accounts/${id}` })
  },

  createAccount(data: {
    name: string
    type: string
    institution?: string
    remark?: string
    initBalance?: number | null
    initDate?: string | null
  }): Promise<AccountVo> {
    return request({ url: '/api/accounts', method: 'POST', data })
  },

  updateAccount(id: string, data: {
    name: string
    type: string
    institution?: string
    remark?: string
    status?: number
  }): Promise<AccountVo> {
    return request({ url: `/api/accounts/${id}`, method: 'PUT', data })
  },

  deleteAccount(id: string): Promise<void> {
    return request({ url: `/api/accounts/${id}`, method: 'DELETE' })
  },

  listRecords(accountId: string): Promise<RecordVo[]> {
    return request({ url: `/api/accounts/${accountId}/records` })
  },

  addRecord(accountId: string, data: {
    balance: number
    recordDate?: string
    remark?: string
  }): Promise<RecordVo> {
    return request({ url: `/api/accounts/${accountId}/records`, method: 'POST', data })
  },

  deleteRecord(recordId: string): Promise<void> {
    return request({ url: `/api/records/${recordId}`, method: 'DELETE' })
  }
}
