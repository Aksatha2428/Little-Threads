package com.ecommerce.orders;

import com.ecommerce.orders.entity.SkuInventory;
import com.ecommerce.orders.repository.OrderRepository;
import com.ecommerce.orders.repository.OrderTrackingEventRepository;
import com.ecommerce.orders.repository.RfqRequestRepository;
import com.ecommerce.orders.repository.SkuInventoryRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OrderAndRfqIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private SkuInventoryRepository skuRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private RfqRequestRepository rfqRepository;

    @Autowired
    private OrderTrackingEventRepository trackingRepository;

    @Value("${orders.upload-dir}")
    private String uploadDir;

    @BeforeEach
    void setUp() {
        trackingRepository.deleteAll();
        rfqRepository.deleteAll();
        orderRepository.deleteAll();
        skuRepository.deleteAll();

        SkuInventory polo = new SkuInventory();
        polo.setSkuId(101L);
        polo.setProductId(1L);
        polo.setSkuCode("LT-POLO-NVY-45Y");
        polo.setProductName("Organic Cotton School Polo Shirt");
        polo.setSize("4-5Y");
        polo.setColor("Navy Blue");
        polo.setRetailPrice(new BigDecimal("499.00"));
        polo.setB2bBulkPrice(new BigDecimal("349.00"));
        polo.setMinB2bQty(10);
        polo.setAvailableQuantity(25);
        polo.setReservedQuantity(0);
        polo.setUpdatedAt(OffsetDateTime.now(ZoneOffset.UTC));
        skuRepository.save(polo);

        SkuInventory uniform = new SkuInventory();
        uniform.setSkuId(301L);
        uniform.setProductId(3L);
        uniform.setSkuCode("LT-UNIF-GRY-89Y");
        uniform.setProductName("Complete School Uniform Set");
        uniform.setSize("8-9Y");
        uniform.setColor("Slate Grey");
        uniform.setRetailPrice(new BigDecimal("1299.00"));
        uniform.setB2bBulkPrice(new BigDecimal("920.00"));
        uniform.setMinB2bQty(20);
        uniform.setAvailableQuantity(50);
        uniform.setReservedQuantity(0);
        uniform.setUpdatedAt(OffsetDateTime.now(ZoneOffset.UTC));
        skuRepository.save(uniform);
    }

    @Test
    void shouldCompleteB2cCheckoutGetCancelAndReleaseStock() throws Exception {
        String payload = """
                {
                  "orderType": "B2C_RETAIL",
                  "shippingAddress": "12 MG Road, Bengaluru",
                  "items": [{"skuId": 101, "quantity": 2}]
                }
                """;

        MvcResult checkoutResult = mockMvc.perform(post("/api/orders/checkout")
                        .header("X-User-Id", "cust-b2c-1")
                        .header("X-User-Role", "B2C")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderType").value("B2C_RETAIL"))
                .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.subtotal").value(998.00))
                .andExpect(jsonPath("$.taxAmount").value(49.90))
                .andExpect(jsonPath("$.totalAmount").value(1047.90))
                .andReturn();

        Long orderId = objectMapper.readTree(checkoutResult.getResponse().getContentAsString()).get("orderId").asLong();

        SkuInventory reserved = skuRepository.findById(101L).orElseThrow();
        assertThat(reserved.getAvailableQuantity()).isEqualTo(23);
        assertThat(reserved.getReservedQuantity()).isEqualTo(2);

        // Unauthorized user cannot read or cancel another user's order
        mockMvc.perform(get("/api/orders/" + orderId)
                        .header("X-User-Id", "other-user")
                        .header("X-User-Role", "B2C"))
                .andExpect(status().isForbidden());

        // Owner views order list & single order
        mockMvc.perform(get("/api/orders")
                        .header("X-User-Id", "cust-b2c-1")
                        .header("X-User-Role", "B2C"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].orderId").value(orderId));

        // Cancel unpaid order and release reserved stock
        mockMvc.perform(post("/api/orders/" + orderId + "/cancel")
                        .header("X-User-Id", "cust-b2c-1")
                        .header("X-User-Role", "B2C"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        SkuInventory released = skuRepository.findById(101L).orElseThrow();
        assertThat(released.getAvailableQuantity()).isEqualTo(25);
        assertThat(released.getReservedQuantity()).isEqualTo(0);
    }

    @Test
    void shouldApplyB2bBulkPricingAndEnforceStockAndRoleRules() throws Exception {
        // B2C customer cannot place B2B_STOCK order
        String b2bPayload = """
                {
                  "orderType": "B2B_STOCK",
                  "items": [{"skuId": 301, "quantity": 20}]
                }
                """;
        mockMvc.perform(post("/api/orders/checkout")
                        .header("X-User-Id", "cust-b2c-1")
                        .header("X-User-Role", "B2C")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(b2bPayload))
                .andExpect(status().isForbidden());

        // B2B customer gets wholesale bulk price (920.00 * 20 = 18400.00 + 5% GST = 19320.00)
        MvcResult res = mockMvc.perform(post("/api/orders/checkout")
                        .header("X-User-Id", "school-b2b-1")
                        .header("X-User-Role", "B2B")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(b2bPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderType").value("B2B_STOCK"))
                .andExpect(jsonPath("$.subtotal").value(18400.00))
                .andExpect(jsonPath("$.taxAmount").value(920.00))
                .andExpect(jsonPath("$.totalAmount").value(19320.00))
                .andReturn();

        Long orderId = objectMapper.readTree(res.getResponse().getContentAsString()).get("orderId").asLong();

        // Insufficient stock returns 409 Conflict
        String tooMuch = """
                {
                  "orderType": "B2B_STOCK",
                  "items": [{"skuId": 301, "quantity": 40}]
                }
                """;
        mockMvc.perform(post("/api/orders/checkout")
                        .header("X-User-Id", "school-b2b-1")
                        .header("X-User-Role", "B2B")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tooMuch))
                .andExpect(status().isConflict());

        // Invalid quantity returns 400 Bad Request
        String badQty = """
                {
                  "orderType": "B2B_STOCK",
                  "items": [{"skuId": 301, "quantity": 0}]
                }
                """;
        mockMvc.perform(post("/api/orders/checkout")
                        .header("X-User-Id", "school-b2b-1")
                        .header("X-User-Role", "B2B")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badQty))
                .andExpect(status().isBadRequest());

        // Missing auth header returns 401 Unauthorized
        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isUnauthorized());

        // Confirm payment and advance manufacturing tracking
        mockMvc.perform(post("/api/orders/" + orderId + "/payment-confirm")
                        .header("X-User-Id", "school-b2b-1")
                        .header("X-User-Role", "B2B")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 19320.00, \"paymentReference\": \"UPI-998877\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.balanceDue").value(0.00));

        // Paid order cannot be cancelled
        mockMvc.perform(post("/api/orders/" + orderId + "/cancel")
                        .header("X-User-Id", "school-b2b-1")
                        .header("X-User-Role", "B2B"))
                .andExpect(status().isConflict());

        // Non-admin cannot advance tracking stage
        mockMvc.perform(post("/api/orders/" + orderId + "/tracking")
                        .header("X-User-Id", "school-b2b-1")
                        .header("X-User-Role", "B2B")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stage\": \"IN_PRODUCTION\", \"remarks\": \"Trying unauthorized\"}"))
                .andExpect(status().isForbidden());

        // Admin advances stage to IN_PRODUCTION -> QUALITY_CHECK -> PACKED -> DISPATCHED -> DELIVERED
        mockMvc.perform(post("/api/orders/" + orderId + "/tracking")
                        .header("X-User-Id", "admin-1")
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stage\": \"IN_PRODUCTION\", \"location\": \"Tiruppur Factory Unit 2\", \"remarks\": \"Cutting & stitching started\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stage").value("IN_PRODUCTION"));

        mockMvc.perform(get("/api/orders/" + orderId + "/tracking")
                        .header("X-User-Id", "school-b2b-1")
                        .header("X-User-Role", "B2B"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStatus").value("IN_PRODUCTION"))
                .andExpect(jsonPath("$.events.length()").value(3));
    }

    @Test
    void shouldCompleteRfqUploadQuoteAcceptAndPaymentFlow() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "school-crest.png", MediaType.IMAGE_PNG_VALUE, new byte[]{1, 2, 3, 4}
        );

        MvcResult uploadRes = mockMvc.perform(multipart("/api/rfq/designs/upload")
                        .file(file)
                        .header("X-User-Id", "school-b2b-2")
                        .header("X-User-Role", "B2B"))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode uploadJson = objectMapper.readTree(uploadRes.getResponse().getContentAsString());
        String fileUrl = uploadJson.get("fileUrl").asText();
        String fileName = uploadJson.get("fileName").asText();

        String rfqPayload = String.format("""
                {
                  "title": "Annual Day Embroidered Polos",
                  "garmentType": "Polo T-Shirt",
                  "fabric": "220 GSM Combed Cotton Pique",
                  "colors": "Royal Blue, White Collar",
                  "sizeBreakdown": "4-5Y:50, 6-7Y:100, 8-9Y:50",
                  "designFileUrl": "%s",
                  "quantity": 200,
                  "targetUnitPrice": 320.00,
                  "customerNotes": "Need embroidered school crest on left chest"
                }
                """, fileUrl);

        MvcResult rfqRes = mockMvc.perform(post("/api/rfq")
                        .header("X-User-Id", "school-b2b-2")
                        .header("X-User-Role", "B2B")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rfqPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andReturn();

        Long rfqId = objectMapper.readTree(rfqRes.getResponse().getContentAsString()).get("rfqId").asLong();

        // Admin submits quotation
        String quotePayload = String.format("""
                {
                  "quotedUnitPrice": 310.00,
                  "quotedTaxRate": 5.00,
                  "advancePercentage": 40.00,
                  "estimatedLeadDays": 18,
                  "validUntil": "%s",
                  "adminNotes": "Includes custom crest embroidery"
                }
                """, LocalDate.now(ZoneOffset.UTC).plusDays(15));

        mockMvc.perform(post("/api/rfq/" + rfqId + "/quote")
                        .header("X-User-Id", "admin-1")
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(quotePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("QUOTED"))
                .andExpect(jsonPath("$.quotedSubtotal").value(62000.00))
                .andExpect(jsonPath("$.quotedTaxAmount").value(3100.00))
                .andExpect(jsonPath("$.quotedTotalAmount").value(65100.00))
                .andExpect(jsonPath("$.requiredAdvanceAmount").value(26040.00));

        // Customer accepts quotation -> creates B2B_CUSTOM order
        MvcResult acceptRes = mockMvc.perform(post("/api/rfq/" + rfqId + "/accept")
                        .header("X-User-Id", "school-b2b-2")
                        .header("X-User-Role", "B2B")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shippingAddress\": \"St. Marys School, Chennai\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderType").value("B2B_CUSTOM"))
                .andExpect(jsonPath("$.totalAmount").value(65100.00))
                .andExpect(jsonPath("$.rfqId").value(rfqId))
                .andReturn();

        Long orderId = objectMapper.readTree(acceptRes.getResponse().getContentAsString()).get("orderId").asLong();

        // Advance payment puts order into PARTIALLY_PAID
        mockMvc.perform(post("/api/orders/" + orderId + "/payment-confirm")
                        .header("X-User-Id", "school-b2b-2")
                        .header("X-User-Role", "B2B")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 26040.00, \"paymentReference\": \"NEFT-ADV-01\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PARTIALLY_PAID"))
                .andExpect(jsonPath("$.advancePaid").value(26040.00))
                .andExpect(jsonPath("$.balanceDue").value(39060.00));

        // Clean up uploaded test file
        Files.deleteIfExists(Path.of(uploadDir).toAbsolutePath().resolve(fileName));
    }
}
