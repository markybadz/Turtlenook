package com.turtlenook.app

import com.turtlenook.app.domain.displayName
import org.junit.Assert.assertEquals
import org.junit.Test

class DisplayNameTest {
    @Test fun capitalisesFirstLetter() = assertEquals("Rius", displayName("rius"))
    @Test fun keepsExistingCapitals() = assertEquals("McKay", displayName("McKay"))
    @Test fun tidiesSpacesAndEachWord() = assertEquals("Mary Ann", displayName("  mary   ann "))
    @Test fun emptyStaysEmpty() = assertEquals("", displayName("   "))
}
