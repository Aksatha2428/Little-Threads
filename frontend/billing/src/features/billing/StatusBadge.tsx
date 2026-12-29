import type { InvoiceStatus, PaymentStatus } from './types';

interface StatusBadgeProps {
  status: InvoiceStatus | PaymentStatus;
}

const STATUS_CLASS: Record<InvoiceStatus | PaymentStatus, string> = {
  DRAFT: 'lt-badge lt-badge-neutral',
  ISSUED: 'lt-badge lt-badge-info',
  PAID: 'lt-badge lt-badge-success',
  VOID: 'lt-badge lt-badge-danger',
  PENDING: 'lt-badge lt-badge-warning',
  SUCCEEDED: 'lt-badge lt-badge-success',
  FAILED: 'lt-badge lt-badge-danger',
  REFUNDED: 'lt-badge lt-badge-neutral',
};

export function StatusBadge({ status }: StatusBadgeProps) {
  return <span className={STATUS_CLASS[status]}>{status}</span>;
}
