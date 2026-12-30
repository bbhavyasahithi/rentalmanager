package com.rental.app.data.model

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class DashboardSummaryDtoTest {
    @Test
    fun decodingKeepsSeparateOutstandingRecordsForSameTenantAcrossTenancies() {
        val payload = """
            {
              "propertyCount": 2,
              "roomCount": 5,
              "occupiedRooms": 4,
              "vacantRooms": 1,
              "expected": 35000.50,
              "collected": 10000.25,
              "outstanding": 25000.25,
              "outstandingItems": [
                {
                  "rentRecordId": "rent-january",
                  "tenancyId": "tenancy-old",
                  "tenantId": "tenant-1",
                  "tenantName": "A Tenant",
                  "propertyId": "property-1",
                  "propertyName": "Green Homes",
                  "roomId": "room-1",
                  "roomNumber": "101",
                  "billingMonth": "2026-01-01",
                  "dueDate": "2026-01-05",
                  "rentDue": 12000.25,
                  "paid": 5000.00,
                  "outstanding": 7000.25,
                  "status": "Partially paid · Overdue"
                },
                {
                  "rentRecordId": "rent-february",
                  "tenancyId": "tenancy-new",
                  "tenantId": "tenant-1",
                  "tenantName": "A Tenant",
                  "propertyId": "property-2",
                  "propertyName": "Lake View",
                  "roomId": "room-4",
                  "roomNumber": "204",
                  "billingMonth": "2026-02-01",
                  "dueDate": "2026-02-05",
                  "rentDue": 13000.25,
                  "paid": 5000.25,
                  "outstanding": 8000.00,
                  "status": "Partially paid"
                },
                {
                  "rentRecordId": "rent-january-second-tenancy",
                  "tenancyId": "tenancy-another",
                  "tenantId": "tenant-1",
                  "tenantName": "A Tenant",
                  "propertyId": "property-1",
                  "propertyName": "Green Homes",
                  "roomId": "room-2",
                  "roomNumber": "102",
                  "billingMonth": "2026-01-01",
                  "dueDate": "2026-01-05",
                  "rentDue": 10000.00,
                  "paid": 0.00,
                  "outstanding": 10000.00,
                  "status": "Overdue"
                }
              ]
            }
        """.trimIndent()

        val summary = Json.decodeFromString<DashboardSummaryDto>(payload)

        assertEquals(3, summary.outstandingItems.size)
        val january = summary.outstandingItems[0]
        val february = summary.outstandingItems[1]
        assertEquals("tenant-1", january.tenantId)
        assertEquals(january.tenantId, february.tenantId)
        assertNotEquals(january.rentRecordId, february.rentRecordId)
        assertNotEquals(january.tenancyId, february.tenancyId)
        assertNotEquals(january.billingMonth, february.billingMonth)
        assertEquals(7000.25, january.outstanding, 0.001)
        assertEquals(8000.00, february.outstanding, 0.001)
        assertEquals("Partially paid · Overdue", january.status)
        val secondJanuary = summary.outstandingItems[2]
        assertEquals(january.tenantId, secondJanuary.tenantId)
        assertEquals(january.billingMonth, secondJanuary.billingMonth)
        assertNotEquals(january.rentRecordId, secondJanuary.rentRecordId)
        assertNotEquals(january.tenancyId, secondJanuary.tenancyId)
        assertEquals(10000.00, secondJanuary.outstanding, 0.001)
        assertEquals(35000.50, summary.expected, 0.001)
        assertEquals(10000.25, summary.collected, 0.001)
        assertEquals(25000.25, summary.outstanding, 0.001)
    }

    @Test
    fun decodesMonthlyExpenseTotalsAndPropertyBreakdown() {
        val payload = """
            {
              "propertyCount": 2,
              "roomCount": 4,
              "occupiedRooms": 3,
              "vacantRooms": 1,
              "expected": 30000.0,
              "collected": 25000.0,
              "outstanding": 5000.0,
              "totalExpenses": 4500.50,
              "netIncome": 20500.50,
              "expensesByProperty": [
                {"propertyId":"p-1","propertyName":"Green Homes","total":3000.50,"expenseCount":2},
                {"propertyId":"p-2","propertyName":"Lake View","total":1500.0,"expenseCount":1}
              ],
              "outstandingItems": []
            }
        """.trimIndent()

        val summary = Json.decodeFromString<DashboardSummaryDto>(payload)

        assertEquals(4500.50, summary.totalExpenses, 0.001)
        assertEquals(20500.50, summary.netIncome, 0.001)
        assertEquals(2, summary.expensesByProperty.size)
        assertEquals("Green Homes", summary.expensesByProperty[0].propertyName)
        assertEquals(3000.50, summary.expensesByProperty[0].total, 0.001)
        assertEquals(2, summary.expensesByProperty[0].expenseCount)
    }

    @Test
    fun missingOutstandingItemsDefaultsToEmptyList() {
        val summary = Json.decodeFromString<DashboardSummaryDto>(
            """{"propertyCount":0,"roomCount":0,"occupiedRooms":0,"vacantRooms":0,"expected":0.0,"collected":0.0,"outstanding":0.0}"""
        )

        assertEquals(emptyList<DashboardOutstandingItemDto>(), summary.outstandingItems)
    }
}
