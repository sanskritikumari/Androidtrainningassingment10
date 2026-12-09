package com.example.jetpackshop

import com.example.jetpackshop.data.money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Plain JVM tests of the shared state (no emulator needed). */
class ShopViewModelTest {

    private val vm = ShopViewModel()
    private val s get() = vm.state.value

    @Test fun startsWithCatalogAndEmptyCart() {
        assertEquals("Android", s.userName)
        assertEquals(3, s.categories.size)
        assertEquals(9, s.items.size)
        assertEquals(3, s.itemsIn("bakery").size)
        assertEquals(0, s.cartCount)
        assertNull(s.lastOrder)
    }

    @Test fun addAndRemoveUpdateCountAndTotal() {
        vm.addToCart(1); vm.addToCart(1); vm.addToCart(8)
        assertEquals(3, s.cartCount)
        assertEquals(2, s.cart[1])
        assertEquals(0.50 * 2 + 3.00, s.cartTotal, 1e-9)
        assertEquals("₹320.00", s.cartTotal.money())
        vm.removeFromCart(1); vm.removeFromCart(1)
        assertTrue("line removed at quantity 0", 1 !in s.cart)
        vm.removeFromCart(5)                     // removing something not in the cart is a no-op
        assertEquals(1, s.cartCount)
    }

    @Test fun ratingIsClampedAndVisibleEverywhere() {
        vm.setRating(3, 4)
        assertEquals(4, s.item(3).rating)
        assertEquals(4, s.itemsIn("fruits").first { it.id == 3 }.rating)
        vm.setRating(3, 9);  assertEquals(5, s.item(3).rating)
        vm.setRating(3, -2); assertEquals(0, s.item(3).rating)
    }

    @Test fun renameFlowsIntoCartLines() {
        vm.addToCart(7)
        vm.renameItem(7, "  Butter croissant ")
        assertEquals("Butter croissant", s.item(7).name)
        assertEquals("Butter croissant", s.cartLines.single().item.name)
    }

    @Test fun placeOrderClearsCartAndKeepsOrder() {
        vm.addToCart(2); vm.addToCart(6)
        val id = vm.placeOrder()
        assertEquals(1001, id)
        assertEquals(0, s.cartCount)
        assertEquals(id, s.lastOrder!!.id)
        assertEquals(1.25, s.lastOrder!!.total, 1e-9)
        vm.addToCart(9)
        assertEquals(1002, vm.placeOrder())
    }

    @Test fun stateIsImmutableSnapshots() {
        val before = s
        vm.setUserName("Priya")
        assertEquals("Android", before.userName)     // old snapshot untouched → Compose sees a NEW object
        assertEquals("Priya", s.userName)
    }
}
