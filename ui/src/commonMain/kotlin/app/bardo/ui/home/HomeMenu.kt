package app.bardo.ui.home

import org.jetbrains.compose.resources.DrawableResource

import org.jetbrains.compose.resources.StringResource

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*

/**
 * The hamburger menu (Figma "Menu hamburguer", node 567:202): profile at the top, then
 * "Minha conta", "Afinador", "Biblioteca", "Perguntas frequentes" and "Sair".
 * Only "Sair" works for now; the others call [onItem] ("chega em breve").
 */
@Composable
fun HomeMenu(
    signingOut: Boolean,
    onItem: (HomeMenuItem) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    deleting: Boolean = false,
    onDeleteAccount: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .width(335.dp)
            .background(MaterialTheme.colorScheme.tertiaryContainer)
            // Lying down the phone is short: the menu scrolls instead of being cut.
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ProfileRow(onClick = { onItem(HomeMenuItem.PROFILE) })
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MenuRow(Res.string.menu_my_account, icon = Res.drawable.ic_profile, iconWidth = 30.dp, iconHeight = 35.dp) { onItem(HomeMenuItem.MY_ACCOUNT) }
            MenuLine()
            MenuRow(Res.string.menu_tuner, icon = Res.drawable.ic_tuner, iconWidth = 30.dp, iconHeight = 20.dp) { onItem(HomeMenuItem.TUNER) }
            MenuLine()
            MenuRow(Res.string.menu_library, icon = Res.drawable.ic_library, iconWidth = 30.dp, iconHeight = 20.dp) { onItem(HomeMenuItem.LIBRARY) }
            MenuLine()
            MenuRow(Res.string.menu_faq, icon = Res.drawable.ic_faq, iconWidth = 30.dp, iconHeight = 20.dp) { onItem(HomeMenuItem.FAQ) }
            MenuLine()
            MenuRow(Res.string.menu_sign_out, icon = Res.drawable.ic_logout, iconWidth = 36.dp, iconHeight = 34.dp, enabled = !signingOut, onClick = onSignOut)
            // TEMPORARY (decided on 2026-12-04): lets the team test the sign-up code with the same e-mail.
            MenuLine()
            MenuRow(Res.string.menu_delete_account, enabled = !deleting, onClick = onDeleteAccount)
        }
    }
}

/** Figma "Frame 48": the white circle (no photo yet), "Meu perfil" and "Gerenciar perfil". */
@Composable
private fun ProfileRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(64.dp).background(MaterialTheme.colorScheme.surface, CircleShape))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(Res.string.menu_my_profile),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Text(
                text = stringResource(Res.string.menu_manage_profile),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }
    }
}

@Composable
private fun MenuRow(
    label: StringResource,
    icon: DrawableResource? = null,
    iconWidth: Dp = 0.dp,
    iconHeight: Dp = 0.dp,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(Modifier.size(width = iconWidth, height = iconHeight), contentAlignment = Alignment.Center) {
                Image(painter = painterResource(icon), contentDescription = null)
            }
        }
        Text(
            text = stringResource(label),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
        )
    }
}

/** Figma "Line 20": thin white line between the items. */
@Composable
private fun MenuLine() {
    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.onTertiaryContainer)
}
