package com.turtlenook.app

import com.turtlenook.app.domain.Validation
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidationTest {
    @Test fun pin_acceptsFourToSixDigits() {
        assertNull(Validation.pinError("2580"))
        assertNull(Validation.pinError("739164"))
    }

    @Test fun pin_rejectsBadInput() {
        assertNotNull(Validation.pinError("123"))       // too short
        assertNotNull(Validation.pinError("1234567"))   // too long
        assertNotNull(Validation.pinError("12a4"))      // not digits
        assertNotNull(Validation.pinError("1111"))      // same digit
        assertNotNull(Validation.pinError("1234"))      // ascending
        assertNotNull(Validation.pinError("9876"))      // descending
    }

    @Test fun pin_confirmMustMatch() {
        assertNull(Validation.pinConfirmError("2580", "2580"))
        assertNotNull(Validation.pinConfirmError("2580", "2581"))
    }

    @Test fun nickname_requiredAndShort() {
        assertNull(Validation.nicknameError("Mia"))
        assertNotNull(Validation.nicknameError("   "))
        assertNotNull(Validation.nicknameError("x".repeat(Validation.NICKNAME_MAX + 1)))
    }

    @Test fun age_isOptionalButBounded() {
        assertNull(Validation.ageError(""))
        assertNull(Validation.ageError("7"))
        assertNotNull(Validation.ageError("1"))
        assertNotNull(Validation.ageError("40"))
        assertNotNull(Validation.ageError("seven"))
    }

    @Test fun activity_titleAndDescription() {
        assertNull(Validation.activityTitleError("Fish tank"))
        assertNotNull(Validation.activityTitleError(""))
        assertNotNull(Validation.activityTitleError("x".repeat(Validation.ACTIVITY_TITLE_MAX + 1)))
        assertNull(Validation.activityDescriptionError(""))
        assertNotNull(Validation.activityDescriptionError("x".repeat(Validation.ACTIVITY_DESC_MAX + 1)))
    }
}
