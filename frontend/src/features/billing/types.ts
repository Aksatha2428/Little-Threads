export type InvoiceStatus = 'DRAFT' | 'ISSUED' | 'PAID' | 'VOID';

export type PaymentStatus = 'PENDING' | 'SUCCEEDED' | 'FAILED' | 'REFUNDED';

export interface InvoiceItemResponse {
  sku: string;
  description: string;
  category: string | null;
  quantity: number;
  unitPrice: number;
  taxRate: number;
  lineTotal: number;
}

export interface InvoiceResponse {
  id: string;
  invoiceNumber: string;
  orderId: string;
  customerId: string;
  customerStateCode: string | null;
  subtotal: number;
  taxAmount: number;
  shippingAmount: number;
  totalAmount: number;
  currency: string;
  status: InvoiceStatus;
  pdfObjectKey: string | null;
  items: InvoiceItemResponse[];
  createdAt: string;
  updatedAt: string;
}

export interface PaymentResponse {
  id: string;
  invoiceId: string;
  orderId: string;
  amount: number;
  currency: string;
  provider: string;
  providerReference: string | null;
  status: PaymentStatus;
  idempotencyKey: string;
  createdAt: string;
  updatedAt: string;
}

export interface ApiErrorPayload {
  timestamp?: string;
  status: number;
  error: string;
  message: string;
}

export interface BillingRequestOptions {
  baseUrl?: string;
  token?: string;
  idempotencyKey?: string;
  signal?: AbortSignal;
}

export interface CheckoutItemDraft {
  sku: string;
  description: string;
  category: string;
  quantity: number;
  unitPrice: number;
  taxRate: number;
}
