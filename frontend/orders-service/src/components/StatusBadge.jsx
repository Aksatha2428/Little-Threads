const STATUS_CLASS_MAP = {
  // OrderStatus
  PENDING_PAYMENT: 'badge-amber',
  PARTIALLY_PAID: 'badge-indigo',
  CONFIRMED: 'badge-blue',
  IN_PRODUCTION: 'badge-purple',
  QUALITY_CHECK: 'badge-indigo',
  PACKED: 'badge-blue',
  DISPATCHED: 'badge-indigo',
  DELIVERED: 'badge-green',
  CANCELLED: 'badge-red',
  // RfqStatus
  SUBMITTED: 'badge-amber',
  UNDER_REVIEW: 'badge-blue',
  QUOTED: 'badge-indigo',
  ACCEPTED: 'badge-green',
  REJECTED: 'badge-red',
  EXPIRED: 'badge-gray',
  // OrderType
  B2C_RETAIL: 'badge-gray',
  B2B_STOCK: 'badge-blue',
  B2B_CUSTOM: 'badge-purple',
};

export default function StatusBadge({ status }) {
  const cls = STATUS_CLASS_MAP[status] || 'badge-gray';
  return <span className={`badge ${cls}`}>{status || 'UNKNOWN'}</span>;
}
