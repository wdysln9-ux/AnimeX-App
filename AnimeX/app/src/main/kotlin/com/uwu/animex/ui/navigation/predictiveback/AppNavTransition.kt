package com.uwu.animex.ui.navigation.predictiveback

import com.uwu.animex.data.local.PredictiveBackAnimation
import com.uwu.animex.data.local.PredictiveBackExitDirection
import top.yukonga.miuix.kmp.nav.runtime.NavProgrammaticEasing
import top.yukonga.miuix.kmp.nav.transition.NavMotion
import top.yukonga.miuix.kmp.nav.transition.NavSettleSpec
import top.yukonga.miuix.kmp.nav.transition.navGraphicsTransition
import top.yukonga.miuix.kmp.nav.transition.NavTransition
import top.yukonga.miuix.kmp.nav.transition.NavTransitions

private val InstantNavTransition =
    navGraphicsTransition(
        opaqueDepth = 1f,
        motion = NavMotion(
            commit = NavSettleSpec.Tween(durationMillis = 1, easing = NavProgrammaticEasing),
            cancel = NavSettleSpec.Tween(durationMillis = 1, easing = NavProgrammaticEasing),
        ),
        scrim = { 0f },
    ) { }

internal fun appNavTransition(
    animation: PredictiveBackAnimation,
    exitDirection: PredictiveBackExitDirection,
    disableAnimations: Boolean = false,
): NavTransition =
    if (disableAnimations) InstantNavTransition else when (animation) {
        PredictiveBackAnimation.None -> NoPredictiveBackTransition
        PredictiveBackAnimation.MIUIX -> NavTransitions.MiuixDefault
        PredictiveBackAnimation.AOSP -> AospNavTransition
        PredictiveBackAnimation.Scale -> scaleNavTransition(exitDirection)
        PredictiveBackAnimation.Classic -> ClassicNavTransition
    }
