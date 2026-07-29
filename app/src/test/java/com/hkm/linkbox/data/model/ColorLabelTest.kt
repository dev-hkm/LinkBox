package com.hkm.linkbox.data.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ColorLabelTest {
    @Test
    fun legacyAndStableNamesResolveToTheSameLabel() {
        assertThat(ColorLabel.fromStored("Blue")).isEqualTo(ColorLabel.BLUE)
        assertThat(ColorLabel.fromStored("BLUE")).isEqualTo(ColorLabel.BLUE)
        assertThat(ColorLabel.fromStored("material you")).isEqualTo(ColorLabel.MATERIAL_YOU)
        assertThat(ColorLabel.fromStored("unknown")).isEqualTo(ColorLabel.DEFAULT)
    }
}
