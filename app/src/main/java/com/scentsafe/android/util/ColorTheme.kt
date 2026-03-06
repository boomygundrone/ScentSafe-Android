package com.scentsafe.android.util

import android.graphics.Color
import com.scentsafe.android.model.DrowsinessState

object AppColors {
    val brandPrimary = Color.parseColor("#B8963F")
    val brandPrimaryLight = Color.parseColor("#D4BA6A")
    val brandPrimaryDark = Color.parseColor("#8A6A24")
    val brandSecondary = Color.parseColor("#3A6B8C")

    val success = Color.parseColor("#22C55E")
    val successLight = Color.parseColor("#DCFCE7")
    val warning = Color.parseColor("#F59E0B")
    val warningLight = Color.parseColor("#FEF3C7")
    val danger = Color.parseColor("#EF4444")
    val dangerLight = Color.parseColor("#FEE2E2")

    val fixedSuccess = Color.parseColor("#00C853")
    val fixedWarning = Color.parseColor("#FFAB00")
    val fixedDanger = Color.parseColor("#D50000")

    val surfaceBackground = Color.parseColor("#F5F4F0")
    val surfaceCard = Color.WHITE

    val onSurfaceHigh = Color.parseColor("#0D1B2A")
    val onSurfaceMedium = Color.parseColor("#4A5568")
    val onSurfaceLow = Color.parseColor("#8896A6")
    val onPrimary = Color.parseColor("#1B1400")

    val strokeColor = Color.parseColor("#D8D6D0")
    val divider = Color.parseColor("#E8E6E0")

    val progressFilled = Color.parseColor("#B8963F")
    val progressEmpty = Color.parseColor("#E8E0CC")

    val splashNavy = Color.parseColor("#0D1B2A")

    fun stateColor(state: DrowsinessState): Int = when (state) {
        DrowsinessState.NORMAL -> fixedSuccess
        DrowsinessState.WARNING -> fixedWarning
        DrowsinessState.DANGER -> fixedDanger
    }

    fun stateBackgroundColor(state: DrowsinessState): Int = when (state) {
        DrowsinessState.NORMAL -> successLight
        DrowsinessState.WARNING -> warningLight
        DrowsinessState.DANGER -> dangerLight
    }
}
