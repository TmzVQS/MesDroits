package app.mesdroits.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/* La barre d'onglets flottante (téléphone), la colonne de gauche (grand écran), et le verre dépoli qui va avec. */

private val canBlur = android.os.Build.VERSION.SDK_INT >= 31

val Tab.icon: ImageVector get() = when (this) { Tab.REQUESTS -> Icons.Outlined.Mail; Tab.PROFILE -> Icons.Outlined.AccountCircle }

/** Ce qui se voit à travers le verre. */
fun Modifier.glassSource(layer: GraphicsLayer): Modifier = if (!canBlur) this else drawWithContent {
    layer.record { this@drawWithContent.drawContent() }
    drawLayer(layer)
}

/** Verre dépoli : le contenu derrière, flouté (Android 12 et plus), sous un voile de la couleur des cartes. */
@Composable
fun Modifier.glass(source: GraphicsLayer, shape: Shape): Modifier {
    val dark = isDark()
    val veil = if (dark) Color(0xFF28282B) else Color.White
    val blur = rememberGraphicsLayer()
    var at by remember { mutableStateOf(Offset.Zero) }
    return shadow(14.dp, shape, ambientColor = Color.Black.copy(.35f), spotColor = Color.Black.copy(.35f)).clip(shape)
        .onGloballyPositioned { at = it.positionInRoot() }
        .drawBehind {
            if (canBlur) {
                val r = 18.dp.toPx()
                blur.renderEffect = BlurEffect(r, r, TileMode.Clamp)
                blur.record { translate(-at.x, -at.y) { drawLayer(source) } }
                drawRect(if (dark) Color.Black else Color.White); drawLayer(blur)
            }
            drawRect(veil.copy(alpha = if (canBlur) .82f else .97f))
        }
        .border(.5.dp, if (dark) Color.White.copy(alpha = .14f) else Color.Black.copy(alpha = .06f), shape)
}

@Composable
private fun RowScope.TabItem(icon: ImageVector, label: String, on: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val src = remember { MutableInteractionSource() }
    val bg by animateColorAsState(if (on) Color(0xFF767680).copy(alpha = if (isDark()) .30f else .13f) else Color.Transparent, label = "onglet")
    val fg = if (on) c.primary else c.onSurface
    Column(modifier.weight(1f).fillMaxHeight().press(src).clip(RoundedCornerShape(50)).background(bg).selectable(on, src, null, role = Role.Tab, onClick = onClick).padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(icon, null, Modifier.size(24.dp), tint = fg)
        TabLabel(label, fg)
    }
}

@Composable
private fun TabLabel(label: String, color: Color) =
    androidx.compose.foundation.text.BasicText(label, maxLines = 1, softWrap = false, style = androidx.compose.ui.text.TextStyle(color = color, fontWeight = FontWeight.SemiBold),
        autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 7.sp, maxFontSize = 11.sp, stepSize = .5.sp), modifier = Modifier.height(15.dp))

/** Barre flottante : les onglets dans une capsule, « Nouvelle demande » à part. */
@Composable
fun FloatingTabs(vm: AppViewModel, source: GraphicsLayer, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val src = remember { MutableInteractionSource() }
    Row(modifier.widthIn(max = 420.dp).fillMaxWidth().padding(horizontal = 12.dp).height(62.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.weight(1f).fillMaxHeight().glass(source, RoundedCornerShape(50)).padding(4.dp)) {
            Tab.entries.forEach { t -> TabItem(t.icon, t.label, vm.tab == t) { vm.selectTab(t) } }
        }
        Column(Modifier.width(84.dp).fillMaxHeight().press(src).shadow(14.dp, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).background(c.primary)
            .clickable(src, androidx.compose.foundation.LocalIndication.current, role = Role.Button) { vm.push(Screen.New) }.semantics(mergeDescendants = true) { contentDescription = "Nouvelle demande" },
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(Icons.Rounded.Add, null, Modifier.size(24.dp), tint = c.onPrimary)
            TabLabel("Nouvelle", c.onPrimary)
        }
    }
}

/** Grand écran (tablette, pliant ouvert) : les onglets dans une colonne à gauche. */
@Composable
fun SideTabs(vm: AppViewModel) {
    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxHeight().width(232.dp).background(c.surfaceContainerLow).statusBarsPadding().padding(horizontal = 12.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Mes droits", fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 12.dp, bottom = 12.dp))
        Tab.entries.forEach { t ->
            val on = vm.tab == t
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (on) c.surfaceContainerHigh else Color.Transparent)
                .selectable(on, role = Role.Tab) { vm.home(); vm.selectTab(t) }.heightIn(min = 48.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(t.icon, null, Modifier.size(23.dp), tint = c.primary); Spacer(Modifier.width(12.dp))
                Text(t.label, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
            }
        }
        Spacer(Modifier.height(12.dp))
        Button(onClick = { vm.home(); vm.push(Screen.New) }, modifier = Modifier.fillMaxWidth()) { Text("Nouvelle demande") }
    }
}
