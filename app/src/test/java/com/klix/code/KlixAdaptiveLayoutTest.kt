package com.klix.code

import androidx.compose.ui.unit.dp
import com.klix.code.ui.adaptive.KlixHeightClass
import com.klix.code.ui.adaptive.KlixWidthClass
import com.klix.code.ui.adaptive.KlixWindowSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KlixAdaptiveLayoutTest {

    @Test
    fun phonePortraitUsesCompactSinglePane() {
        val spec = KlixWindowSpec.fromDimensions(widthDp = 390.dp, heightDp = 844.dp)

        assertEquals(KlixWidthClass.COMPACT, spec.widthClass)
        assertEquals(KlixHeightClass.MEDIUM, spec.heightClass)
        assertFalse(spec.isLandscape)
        assertFalse(spec.isCompactHeight)
        assertFalse(spec.useTwoPane)
        assertFalse(spec.useSplitWorkspace)
    }

    @Test
    fun phoneLandscapeDetectsCompactHeightAndTwoPane() {
        val spec = KlixWindowSpec.fromDimensions(widthDp = 800.dp, heightDp = 360.dp)

        assertEquals(KlixWidthClass.MEDIUM, spec.widthClass)
        assertEquals(KlixHeightClass.COMPACT, spec.heightClass)
        assertTrue(spec.isLandscape)
        assertTrue(spec.isCompactHeight)
        assertTrue(spec.useTwoPane)
        assertFalse(spec.useSplitWorkspace)
        assertFalse(spec.isTabletViewport)
    }

    @Test
    fun tabletPortraitUsesTwoPaneWithoutSplitWorkspace() {
        val spec = KlixWindowSpec.fromDimensions(widthDp = 720.dp, heightDp = 1100.dp)

        assertEquals(KlixWidthClass.MEDIUM, spec.widthClass)
        assertEquals(KlixHeightClass.EXPANDED, spec.heightClass)
        assertFalse(spec.isLandscape)
        assertFalse(spec.isCompactHeight)
        assertTrue(spec.useTwoPane)
        assertFalse(spec.useSplitWorkspace)
        assertTrue(spec.isTabletViewport)
    }

    @Test
    fun tabletLandscapeEnablesExpandedSplitWorkspace() {
        val spec = KlixWindowSpec.fromDimensions(widthDp = 1000.dp, heightDp = 600.dp)

        assertEquals(KlixWidthClass.EXPANDED, spec.widthClass)
        assertEquals(KlixHeightClass.MEDIUM, spec.heightClass)
        assertTrue(spec.isLandscape)
        assertFalse(spec.isCompactHeight)
        assertTrue(spec.useTwoPane)
        assertTrue(spec.useSplitWorkspace)
        assertTrue(spec.isTabletViewport)
    }
}

