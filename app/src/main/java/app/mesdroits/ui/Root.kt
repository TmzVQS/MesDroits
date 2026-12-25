package app.mesdroits.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

/** Où l'on est : la profondeur (pour le sens du glissement), l'écran, l'onglet dessous. */
private data class Place(val depth: Int, val screen: Screen, val tab: Tab) {
    val key: String get() = if (screen == Screen.Home) "tab:$tab" else "s$depth:$screen"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Root(vm: AppViewModel) {
    // Retour depuis Profil : les demandes d'abord, puis on quitte
    BackHandler(enabled = vm.stack.size > 1 || vm.tab != Tab.REQUESTS) { if (!vm.back()) vm.tab = Tab.REQUESTS }
    val tabs = rememberSaveableStateHolder()
    val c = MaterialTheme.colorScheme
    val behind = rememberGraphicsLayer()
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val atHome = vm.screen == Screen.Home
    CompositionLocalProvider(LocalContentColor provides c.onBackground, LocalTextStyle provides MaterialTheme.typography.bodyLarge) {
        BoxWithConstraints(Modifier.fillMaxSize().background(c.background)) {
            val wide = maxWidth >= 840.dp
            // En paysage, l'encoche et les boutons du téléphone sont sur les côtés
            Row(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
                if (wide) SideTabs(vm)
                // Un écran ouvert arrive de la droite et repart par là, comme une feuille posée sur l'autre
                AnimatedContent(Place(vm.stack.size, vm.screen, vm.tab), Modifier.weight(1f).fillMaxHeight().then(if (atHome && !wide) Modifier.glassSource(behind) else Modifier),
                    contentKey = { it.key }, label = "écran", transitionSpec = {
                        val t = tween<IntOffset>(320, easing = SoftCurve)
                        when {
                            targetState.depth > initialState.depth -> (slideInHorizontally(t) { it } togetherWith slideOutHorizontally(t) { -it / 4 }).apply { targetContentZIndex = 1f }
                            targetState.depth < initialState.depth -> (slideInHorizontally(t) { -it / 4 } togetherWith slideOutHorizontally(t) { it }).apply { targetContentZIndex = -1f }
                            else -> EnterTransition.None togetherWith ExitTransition.None
                        }.using(null)
                    }) { place ->
                    val tab = place.screen == Screen.Home
                    CompositionLocalProvider(LocalBottomPad provides if (tab && !wide) nav + 88.dp else nav + 24.dp) {
                        // Grand écran : contenu centré, pas plus large qu'un grand téléphone
                        Box(Modifier.fillMaxSize().background(c.background), contentAlignment = Alignment.TopCenter) {
                            Box(Modifier.widthIn(max = 720.dp).fillMaxSize().then(if (tab) Modifier.statusBarsPadding() else Modifier).imePadding()) {
                                when (val s = place.screen) {
                                    Screen.Home -> tabs.SaveableStateProvider(place.key) { if (place.tab == Tab.REQUESTS) HomeScreen(vm) else ProfileScreen(vm) }
                                    Screen.New -> NewScreen(vm)
                                    is Screen.Detail -> DetailScreen(vm, s.id)
                                    Screen.Identity -> IdentityScreen(vm)
                                    Screen.About -> AboutScreen(vm)
                                }
                            }
                        }
                    }
                }
            }
            if (atHome && !wide && !WindowInsets.isImeVisible) FloatingTabs(vm, behind, Modifier.align(Alignment.BottomCenter).padding(bottom = maxOf(nav, 10.dp)))
        }
    }
}
