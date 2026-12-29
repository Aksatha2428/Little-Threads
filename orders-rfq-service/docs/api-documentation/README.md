# Orders, Custom RFQ & Tracking API Documentation (`orders-rfq-service`)

Base URL: `http://localhost:8083` (also routed via API Gateway at `/api/orders/**` and `/api/rfq/**`)
Swagger UI: `http://localhost:8083/swagger-ui.html`

## Required Request Headers (Forwarded by API Gateway)
- `X-User-Id`: Authenticated customer or admin ID (missing header returns `401 Unauthorized`).
- `X-User-Role`: `B2C`, `B2B`, or `ADMIN` (defaults to `B2C` if omitted).

## 1. SKU Catalog & Live Inventory
| Method | Endpoint | Access | Description |
| --- | --- | --- | --- |
| `GET` | `/api/orders/catalog/skus` | Public | List seeded SKUs with `retailPrice`, `b2bBulkPrice`, `minB2bQty`, `availableQuantity`, `reservedQuantity` |

## 2. Order Management & Tracking
| Method | Endpoint | Access | Description |
| --- | --- | --- | --- |
| `POST` | `/api/orders/checkout` | B2C / B2B / ADMIN | Validates & reserves stock transactionally (`PESSIMISTIC_WRITE`), computes B2C retail or B2B bulk prices + GST (5%/12%), creates order |
| `GET` | `/api/orders` | Authenticated | List orders belonging to the logged-in customer (`X-User-Id`) |
| `GET` | `/api/orders/admin/all` | ADMIN | List all orders across all customers |
| `GET` | `/api/orders/{orderId}` | Owner / ADMIN | Get full details and line items for one order (`403` for non-owners) |
| `POST` | `/api/orders/{orderId}/cancel` | Owner / ADMIN | Cancels an unpaid `PENDING_PAYMENT` order and releases reserved stock back to `available_quantity` |
| `POST` | `/api/orders/{orderId}/payment-confirm` | Owner / ADMIN | Records advance/full payment, updates `advancePaid`/`balanceDue`, transitions status (`PARTIALLY_PAID` / `CONFIRMED`) |
| `GET` | `/api/orders/{orderId}/tracking` | Owner / ADMIN | Returns current status, lifecycle stages, and chronological tracking events |
| `POST` | `/api/orders/{orderId}/tracking` | ADMIN | Advances order stage (`CONFIRMED` → `IN_PRODUCTION` → `QUALITY_CHECK` → `PACKED` → `DISPATCHED` → `DELIVERED`) |

> Note: `/orders/**` aliases `/api/orders/**` and `/rfq/**` aliases `/api/rfq/**` for direct service calls.

## 3. Custom Orders (RFQ)
| Method | Endpoint | Access | Description |
| --- | --- | --- | --- |
| `POST` | `/api/rfq/designs/upload` | Authenticated | Multipart upload (`file`) for `.png`, `.jpg`, `.jpeg`, `.webp`, `.pdf`, `.svg` |
| `GET` | `/api/rfq/designs/{filename}` | Public | Serves uploaded design file |
| `POST` | `/api/rfq` | Authenticated | Submit custom garment RFQ (fabric, colors, size breakdown, logo/design URL, quantity) |
| `GET` | `/api/rfq` | Authenticated | List RFQs for the logged-in customer |
| `GET` | `/api/rfq/admin/all` | ADMIN | List all RFQs across customers |
| `GET` | `/api/rfq/{rfqId}` | Owner / ADMIN | View details of a single RFQ |
| `POST` | `/api/rfq/{rfqId}/quote` | ADMIN | Issue unit price, GST %, advance %, lead days, and validity date (`QUOTED`) |
| `POST` | `/api/rfq/{rfqId}/accept` | Owner / ADMIN | Accepts quotation and creates a `B2B_CUSTOM` order inside the same transaction |
| `POST` | `/api/rfq/{rfqId}/reject` | Owner / ADMIN | Rejects quotation (`REJECTED`) |
