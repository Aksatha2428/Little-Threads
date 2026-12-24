import type {
  ApiErrorPayload,
  BillingRequestOptions,
  InvoiceResponse,
  PaymentResponse,
} from './types';

const DEFAULT_BASE_URL = '/api/v1/billing';

export class BillingApiError extends Error {
  public readonly status: number;
  public readonly error: string;
  public readonly timestamp?: string;

  constructor(payload: ApiErrorPayload) {
    super(payload.message || payload.error || `Billing API error (${payload.status})`);
    this.name = 'BillingApiError';
    this.status = payload.status;
    this.error = payload.error;
    this.timestamp = payload.timestamp;
  }

  get userMessage(): string {
    switch (this.status) {
      case 400:
        return `Invalid request: ${this.message}`;
      case 401:
        return 'Authentication required. Please sign in and try again.';
      case 404:
        return `Record not found: ${this.message}`;
      case 409:
        return `Idempotency conflict: ${this.message}`;
      case 422:
        return `Billing state error: ${this.message}`;
      default:
        return this.message;
    }
  }
}

export function createIdempotencyKey(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID();
  }
  return `lt-${Date.now()}-${Math.random().toString(36).slice(2, 11)}`;
}

function buildHeaders(options?: BillingRequestOptions): Headers {
  const headers = new Headers();
  headers.set('Accept', 'application/json');
  if (options?.token && options.token.trim().length > 0) {
    headers.set('Authorization', `Bearer ${options.token.trim()}`);
  }
  if (options?.idempotencyKey && options.idempotencyKey.trim().length > 0) {
    headers.set('Idempotency-Key', options.idempotencyKey.trim());
  }
  return headers;
}

async function parseErrorResponse(response: Response): Promise<BillingApiError> {
  const fallback: ApiErrorPayload = {
    status: response.status,
    error: response.statusText || 'Error',
    message: `Request failed with status ${response.status}`,
  };

  try {
    const contentType = response.headers.get('content-type') || '';
    if (contentType.includes('application/json')) {
      const json = (await response.json()) as Partial<ApiErrorPayload>;
      return new BillingApiError({
        status: json.status ?? response.status,
        error: json.error ?? fallback.error,
        message: json.message ?? fallback.message,
        timestamp: json.timestamp,
      });
    }
    const text = await response.text();
    if (text.trim().length > 0) {
      return new BillingApiError({ ...fallback, message: text.trim() });
    }
  } catch {
    // Ignore body parse failure and return status-based error
  }
  return new BillingApiError(fallback);
}

async function requestJson<T>(path: string, options?: BillingRequestOptions): Promise<T> {
  const baseUrl = (options?.baseUrl ?? DEFAULT_BASE_URL).replace(/\/+$/, '');
  const response = await fetch(`${baseUrl}${path}`, {
    method: 'GET',
    headers: buildHeaders(options),
    signal: options?.signal,
  });

  if (!response.ok) {
    throw await parseErrorResponse(response);
  }
  return (await response.json()) as T;
}

export async function getInvoiceById(
  invoiceId: string,
  options?: BillingRequestOptions,
): Promise<InvoiceResponse> {
  return requestJson<InvoiceResponse>(`/invoices/${encodeURIComponent(invoiceId.trim())}`, options);
}

export async function getInvoiceByOrderId(
  orderId: string,
  options?: BillingRequestOptions,
): Promise<InvoiceResponse> {
  return requestJson<InvoiceResponse>(
    `/invoices/by-order/${encodeURIComponent(orderId.trim())}`,
    options,
  );
}

export async function downloadInvoicePdf(
  invoiceId: string,
  options?: BillingRequestOptions,
): Promise<Blob> {
  const baseUrl = (options?.baseUrl ?? DEFAULT_BASE_URL).replace(/\/+$/, '');
  const headers = buildHeaders(options);
  headers.set('Accept', 'application/pdf');

  const response = await fetch(
    `${baseUrl}/invoices/${encodeURIComponent(invoiceId.trim())}/pdf`,
    {
      method: 'GET',
      headers,
      signal: options?.signal,
    },
  );

  if (!response.ok) {
    throw await parseErrorResponse(response);
  }
  return response.blob();
}

export function triggerPdfDownload(blob: Blob, filename: string): void {
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = filename.endsWith('.pdf') ? filename : `${filename}.pdf`;
  document.body.appendChild(link);
  link.click();
  link.remove();
  URL.revokeObjectURL(url);
}

export async function getPaymentById(
  paymentId: string,
  options?: BillingRequestOptions,
): Promise<PaymentResponse> {
  return requestJson<PaymentResponse>(`/payments/${encodeURIComponent(paymentId.trim())}`, options);
}

export async function getPaymentsByOrderId(
  orderId: string,
  options?: BillingRequestOptions,
): Promise<PaymentResponse[]> {
  return requestJson<PaymentResponse[]>(
    `/payments/by-order/${encodeURIComponent(orderId.trim())}`,
    options,
  );
}

export function formatMoney(amount: number, currency = 'INR'): string {
  try {
    return new Intl.NumberFormat('en-IN', {
      style: 'currency',
      currency: currency || 'INR',
      minimumFractionDigits: 2,
      maximumFractionDigits: 2,
    }).format(amount);
  } catch {
    return `${currency} ${amount.toFixed(2)}`;
  }
}
