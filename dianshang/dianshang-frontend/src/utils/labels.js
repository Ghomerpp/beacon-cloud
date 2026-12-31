// 状态字典（中文展示 + el-tag 颜色）
export const ROLE_NAMES = {
  BOSS: '老板',
  PURCHASER: '采购员',
  WAREHOUSE: '仓管',
  FINANCE: '财务'
}

export const PO_STATUS = {
  DRAFT: { text: '待下单', type: 'info' },
  ORDERED: { text: '已下单待支付', type: 'warning' },
  PAID: { text: '已支付', type: 'primary' },
  PARTIAL: { text: '部分到货', type: 'warning' },
  RECEIVED: { text: '已收齐', type: 'success' },
  SHORT_CLOSED: { text: '短收结束（有未发）', type: 'warning' },
  SETTLED: { text: '已对账结算', type: 'success' },
  CLOSED: { text: '已关闭', type: 'info' }
}

export const BATCH_STATUS = {
  ARRIVED: { text: '待质检', type: 'warning' },
  CHECKED: { text: '已质检', type: 'primary' },
  STORED: { text: '已入库', type: 'success' }
}

// 仓库「待收货订单」的状态口径：支付后=未收齐，部分到货仍属未收齐
export const PENDING_PO_STATUS = {
  PAID: { text: '未收齐', type: 'warning' },
  PARTIAL: { text: '部分到货（未收齐）', type: 'warning' }
}

export const RECON_STATUS = {
  PENDING: { text: '待老板确认', type: 'warning' },
  CONFIRMED: { text: '已确认待付', type: 'primary' },
  PAID: { text: '已付款', type: 'success' }
}

export const NEED_STATUS = {
  OPEN: { text: '待处理', type: 'warning' },
  CONVERTED: { text: '已转采购单', type: 'success' },
  CLOSED: { text: '已关闭', type: 'info' }
}

export const NEED_REASON = {
  SHORTAGE: { text: '断货', type: 'danger' },
  LOW_STOCK: { text: '低库存', type: 'warning' }
}

export const DIFF_TYPE = {
  NONE: { text: '无差异', type: 'success' },
  DAMAGED: { text: '破损', type: 'danger' },
  MISSING: { text: '未发', type: 'danger' },
  MIXED: { text: '破损+未发', type: 'danger' }
}

export const HANDLE_WAY = {
  DEDUCT: '扣减不付',
  CLAIM: '标记索赔（仅记录，线下跟进）'
}

export const CHANGE_TYPE = {
  INBOUND: '入库',
  SALES_OUT: '销售出库',
  ADJUST: '调整'
}

export const MONEY = (v) => (v == null ? '-' : '¥' + Number(v).toFixed(2))

export const IMG = (path) => (path ? '/images/' + path : '')
