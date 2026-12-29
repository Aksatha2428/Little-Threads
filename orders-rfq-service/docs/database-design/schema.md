# Database Design (`little_threads_orders` — PostgreSQL 16+)

Managed exclusively via Flyway migrations in `src/main/resources/db/migration/`:
1. `V1__init_orders_schema.sql` — `orders` and `order_items` tables with financial `CHECK` constraints (`total_amount = subtotal + tax_amount`, `balance_due = total_amount - advance_paid`, `line_total = unit_price * quantity`).
2. `V2__add_rfq_tracking_and_sku_inventory.sql` — extends `orders` (`shipping_address`, `notes`, `rfq_id`) and adds:
   - `rfq_requests` (custom garment specs, uploaded design/logo links, admin quotation breakdown, `converted_order_id`)
   - `order_tracking_events` (immutable stage timeline per order)
   - `sku_inventory` (optimistic `@Version` + pessimistic `SELECT ... FOR UPDATE` stock counts + 6 seeded children's wear SKUs)

## Entity Relationships
- `orders (1) ────< (N) order_items` (`ON DELETE CASCADE`, `UNIQUE (order_id, sku_id)`)
- `orders (1) ────< (N) order_tracking_events` (`ON DELETE CASCADE`)
- `rfq_requests (1) ──── (0..1) orders` (`rfq_requests.converted_order_id` ↔ `orders.rfq_id`)
