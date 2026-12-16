package com.example.data.city

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CityBalanceCalculatorTest {

    private val sampleProducts = listOf(
        ProductDefinitionData(
            id = "iron",
            name = "Demir Cevheri",
            facilityId = "iron_mine",
            recipe = emptyList()
        ),
        ProductDefinitionData(
            id = "coal",
            name = "Taş Kömürü",
            facilityId = "coal_mine",
            recipe = emptyList()
        ),
        ProductDefinitionData(
            id = "chemicals",
            name = "Endüstriyel Kimyasallar",
            facilityId = "chemical_plant",
            recipe = emptyList()
        ),
        ProductDefinitionData(
            id = "copper",
            name = "Bakır",
            facilityId = "copper_mine",
            recipe = emptyList()
        ),
        ProductDefinitionData(
            id = "crude_oil",
            name = "Ham Petrol",
            facilityId = "oil_well",
            recipe = emptyList()
        ),
        ProductDefinitionData(
            id = "steel",
            name = "Çelik",
            facilityId = "steel_mill",
            recipe = listOf(
                RecipeInputData("iron", 2),
                RecipeInputData("coal", 1)
            )
        ),
        ProductDefinitionData(
            id = "wire",
            name = "Bakır Kablo",
            facilityId = "wire_factory",
            recipe = listOf(
                RecipeInputData("copper", 1),
                RecipeInputData("chemicals", 1)
            )
        ),
        ProductDefinitionData(
            id = "plastic",
            name = "Polimer Plastik",
            facilityId = "plastic_factory",
            recipe = listOf(
                RecipeInputData("chemicals", 1),
                RecipeInputData("crude_oil", 1)
            )
        )
    )

    @Test
    fun `test empty city returns all products with irrelevant status and zero counts`() {
        val report = CityBalanceCalculator.calculateReport(
            cityId = "eskisehir",
            plate = 26,
            facilities = emptyList(),
            warehouses = emptyList(),
            allProducts = sampleProducts
        )

        assertEquals("eskisehir", report.cityId)
        assertEquals(26, report.plate)
        assertEquals(sampleProducts.size, report.items.size)
        assertEquals(0, report.facilityCount)
        assertEquals(0, report.playerCount)
        assertTrue("Boş şehirde fırsat özeti boş olmalı", report.opportunitySummary.isEmpty())

        for (item in report.items) {
            assertEquals(0L, item.stock)
            assertEquals(0L, item.need)
            assertNull("İhtiyaç sıfırken coverage null olmalı", item.coverage)
            assertNull("İhtiyaç sıfırken supplyRatio null olmalı", item.supplyRatio)
            assertEquals(0L, item.deficit)
            assertEquals(0L, item.surplus)
            assertEquals(DurumTipi.ALAKASIZ, item.status)
        }
    }

    @Test
    fun `test single facility calculates correct input needs and deficits`() {
        // Çelik Fabrikası: 1 birim çelik için 2 demir + 1 kömür ister
        // Saatte 100 birim üretim, 24 saatte:
        // Demir ihtiyacı: 2 * 100 * 24 = 4800 birim
        // Kömür ihtiyacı: 1 * 100 * 24 = 2400 birim
        val facility = FacilityInputData(
            facilityId = "fac_steel_1",
            facilityType = "steel_mill",
            level = 2,
            cityId = "sivas",
            ownerPlayerId = "player_1",
            productionRatePerHour = 100.0,
            isOperating = true
        )

        val report = CityBalanceCalculator.calculateReport(
            cityId = "sivas",
            plate = 58,
            facilities = listOf(facility),
            warehouses = emptyList(),
            allProducts = sampleProducts,
            needHorizonHours = 24.0
        )

        assertEquals(1, report.facilityCount)
        assertEquals(1, report.playerCount)

        val ironBalance = report.items.find { it.productId == "iron" }
        assertNotNull(ironBalance)
        assertEquals(4800L, ironBalance!!.need)
        assertEquals(0L, ironBalance.stock)
        assertEquals(4800L, ironBalance.deficit)
        assertEquals(0.0f, ironBalance.coverage)
        assertEquals(0.0f, ironBalance.supplyRatio)
        assertEquals(DurumTipi.KRITIK_ACIK, ironBalance.status)

        val coalBalance = report.items.find { it.productId == "coal" }
        assertNotNull(coalBalance)
        assertEquals(2400L, coalBalance!!.need)
        assertEquals(2400L, coalBalance.deficit)
        assertEquals(DurumTipi.KRITIK_ACIK, coalBalance.status)

        // Fırsat özetinde ilk sırada en yüksek açığa sahip demir, ikinci sırada kömür olmalı
        assertEquals(2, report.opportunitySummary.size)
        assertEquals("iron", report.opportunitySummary[0].productId)
        assertEquals("coal", report.opportunitySummary[1].productId)
    }

    @Test
    fun `test multiple players stocking same product sums correctly`() {
        val w1 = WarehouseStockInputData(
            facilityOrWarehouseId = "w_p1",
            ownerPlayerId = "player_1",
            cityId = "istanbul",
            items = mapOf("iron" to 500L, "coal" to 100L)
        )
        val w2 = WarehouseStockInputData(
            facilityOrWarehouseId = "w_p2",
            ownerPlayerId = "player_2",
            cityId = "istanbul",
            items = mapOf("iron" to 300L, "coal" to 400L)
        )
        val w3 = WarehouseStockInputData(
            facilityOrWarehouseId = "w_p3",
            ownerPlayerId = "player_3",
            cityId = "istanbul",
            items = mapOf("iron" to 200L)
        )

        val report = CityBalanceCalculator.calculateReport(
            cityId = "istanbul",
            plate = 34,
            facilities = emptyList(),
            warehouses = listOf(w1, w2, w3),
            allProducts = sampleProducts
        )

        val ironBalance = report.items.find { it.productId == "iron" }
        assertNotNull(ironBalance)
        assertEquals("Tüm oyuncuların stokları toplanmalı (500 + 300 + 200)", 1000L, ironBalance!!.stock)
        assertEquals(3, report.playerCount)
        assertEquals(DurumTipi.SADECE_ARZ, ironBalance.status)

        val coalBalance = report.items.find { it.productId == "coal" }
        assertNotNull(coalBalance)
        assertEquals(500L, coalBalance!!.stock)
    }

    @Test
    fun `test need zero and stock positive evaluates to ONLY_SUPPLY`() {
        val warehouse = WarehouseStockInputData(
            facilityOrWarehouseId = "w_1",
            ownerPlayerId = "player_1",
            cityId = "bursa",
            items = mapOf("crude_oil" to 1500L)
        )

        val report = CityBalanceCalculator.calculateReport(
            cityId = "bursa",
            plate = 16,
            facilities = emptyList(),
            warehouses = listOf(warehouse),
            allProducts = sampleProducts
        )

        val oil = report.items.find { it.productId == "crude_oil" }
        assertNotNull(oil)
        assertEquals(0L, oil!!.need)
        assertEquals(1500L, oil.stock)
        assertNull(oil.coverage)
        assertNull(oil.supplyRatio)
        assertEquals(0L, oil.deficit)
        assertEquals(1500L, oil.surplus)
        assertEquals(DurumTipi.SADECE_ARZ, oil.status)
    }

    @Test
    fun `test stock greater than need evaluates to saturated with surplus`() {
        // İhtiyaç: 1000 birim demir
        // Tesis: Saatlik 50 birim çelik, 10 saatlik ufukta: 2 * 50 * 10 = 1000 demir
        val facility = FacilityInputData(
            facilityId = "fac_1",
            facilityType = "steel_mill",
            level = 1,
            cityId = "kocaeli",
            ownerPlayerId = "player_1",
            productionRatePerHour = 50.0
        )
        // Stok: 2500 birim demir
        val warehouse = WarehouseStockInputData(
            facilityOrWarehouseId = "w_1",
            ownerPlayerId = "player_1",
            cityId = "kocaeli",
            items = mapOf("iron" to 2500L)
        )

        val report = CityBalanceCalculator.calculateReport(
            cityId = "kocaeli",
            plate = 41,
            facilities = listOf(facility),
            warehouses = listOf(warehouse),
            allProducts = sampleProducts,
            needHorizonHours = 10.0
        )

        val iron = report.items.find { it.productId == "iron" }
        assertNotNull(iron)
        assertEquals(1000L, iron!!.need)
        assertEquals(2500L, iron.stock)
        assertEquals(1.0f, iron.coverage)
        assertEquals(2.5f, iron.supplyRatio)
        assertEquals(0L, iron.deficit)
        assertEquals(1500L, iron.surplus)
        assertEquals(DurumTipi.DOYGUN, iron.status)
    }

    @Test
    fun `test same ingredient consumed by multiple facilities aggregates accurately`() {
        // chemicals hem wire_factory hem plastic_factory için girdi
        // wire_factory: 1 chemicals / birim, 50 birim/saat * 24s = 1200 kimyasal
        // plastic_factory: 1 chemicals / birim, 80 birim/saat * 24s = 1920 kimyasal
        // Toplam kimyasal ihtiyacı = 3120 birim
        val f1 = FacilityInputData(
            facilityId = "fac_wire",
            facilityType = "wire_factory",
            level = 1,
            cityId = "izmir",
            ownerPlayerId = "p1",
            productionRatePerHour = 50.0
        )
        val f2 = FacilityInputData(
            facilityId = "fac_plastic",
            facilityType = "plastic_factory",
            level = 2,
            cityId = "izmir",
            ownerPlayerId = "p2",
            productionRatePerHour = 80.0
        )

        val report = CityBalanceCalculator.calculateReport(
            cityId = "izmir",
            plate = 35,
            facilities = listOf(f1, f2),
            warehouses = emptyList(),
            allProducts = sampleProducts,
            needHorizonHours = 24.0
        )

        val chem = report.items.find { it.productId == "chemicals" }
        assertNotNull(chem)
        assertEquals(3120L, chem!!.need)
        assertEquals(3120L, chem.deficit)
    }

    @Test
    fun `test decimal and rounding precision`() {
        // 33.333 birim/saat * 24 saat = 799.992 birim -> round ile 800L
        val facility = FacilityInputData(
            facilityId = "fac_f1",
            facilityType = "steel_mill",
            level = 1,
            cityId = "adana",
            ownerPlayerId = "p1",
            productionRatePerHour = 33.3333333333
        )

        val report = CityBalanceCalculator.calculateReport(
            cityId = "adana",
            plate = 1,
            facilities = listOf(facility),
            warehouses = emptyList(),
            allProducts = sampleProducts,
            needHorizonHours = 24.0
        )

        val coal = report.items.find { it.productId == "coal" }
        assertNotNull(coal)
        assertEquals(800L, coal!!.need)
    }

    @Test
    fun `test sorting options work correctly`() {
        val items = listOf(
            CityProductBalance("c", stock = 100L, need = 500L, coverage = 0.2f, supplyRatio = 0.2f, deficit = 400L, surplus = 0L, status = DurumTipi.KRITIK_ACIK),
            CityProductBalance("a", stock = 800L, need = 200L, coverage = 1.0f, supplyRatio = 4.0f, deficit = 0L, surplus = 600L, status = DurumTipi.DOYGUN),
            CityProductBalance("b", stock = 50L, need = 1000L, coverage = 0.05f, supplyRatio = 0.05f, deficit = 950L, surplus = 0L, status = DurumTipi.KRITIK_ACIK)
        )

        val sortedDeficit = CityBalanceCalculator.sortItems(items, BalanceSortOption.DEFICIT_DESC)
        assertEquals("b", sortedDeficit[0].productId) // 950
        assertEquals("c", sortedDeficit[1].productId) // 400
        assertEquals("a", sortedDeficit[2].productId) // 0

        val sortedSurplus = CityBalanceCalculator.sortItems(items, BalanceSortOption.SURPLUS_DESC)
        assertEquals("a", sortedSurplus[0].productId) // 600

        val sortedName = CityBalanceCalculator.sortItems(items, BalanceSortOption.NAME_ASC)
        assertEquals("a", sortedName[0].productId)
        assertEquals("b", sortedName[1].productId)
        assertEquals("c", sortedName[2].productId)
    }
}
