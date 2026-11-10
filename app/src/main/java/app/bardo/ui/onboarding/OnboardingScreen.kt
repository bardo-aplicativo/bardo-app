package app.bardo.ui.onboarding

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.bardo.R
import kotlinx.coroutines.launch

private const val PAGE_COUNT = 3

/**
 * Figma "Onboarding 1 to 3". Swipe sideways or tap anywhere to move on; after the third page the
 * login starts. (Figma has no "next" button: the Interface team may want to add one.)
 */
@Composable
fun OnboardingScreen(onFinished: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { PAGE_COUNT })
    val scope = rememberCoroutineScope()
    HorizontalPager(
        state = pagerState,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.onboarding_next)) {
                val next = pagerState.currentPage + 1
                if (next < PAGE_COUNT) scope.launch { pagerState.animateScrollToPage(next) } else onFinished()
            },
    ) { page ->
        when (page) {
            0 -> OnboardingPage(mascot = R.drawable.img_mascot_lute, centerText = true) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        text = stringResource(R.string.onboarding_1_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.tertiary,
                        textAlign = TextAlign.Center,
                    )
                    Image(
                        painter = painterResource(R.drawable.img_logo_color),
                        contentDescription = stringResource(R.string.logo_description),
                        modifier = Modifier.widthIn(max = 300.dp).fillMaxWidth(),
                    )
                }
            }
            1 -> OnboardingPage(mascot = R.drawable.img_mascot_lute) {
                TwoToneText(stringResource(R.string.onboarding_2_title) + "\n", stringResource(R.string.onboarding_2_highlight))
            }
            else -> OnboardingPage(mascot = R.drawable.img_mascot_open_arms) {
                TwoToneText(stringResource(R.string.onboarding_3_title) + " ", stringResource(R.string.onboarding_3_highlight))
            }
        }
    }
}

/** One page: text on the left, the pigeon on the right. Weights follow the Figma frame (917 dp wide). */
@Composable
private fun OnboardingPage(
    @DrawableRes mascot: Int,
    centerText: Boolean = false,
    text: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.weight(112f))
        Box(
            modifier = Modifier.weight(434f),
            contentAlignment = if (centerText) Alignment.Center else Alignment.CenterStart,
        ) { text() }
        Spacer(Modifier.weight(55f))
        Column(Modifier.weight(196f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.weight(53f))
            Image(
                painter = painterResource(mascot),
                contentDescription = stringResource(R.string.mascot_description),
                modifier = Modifier.weight(333f),
            )
            Spacer(Modifier.weight(26f))
        }
        Spacer(Modifier.weight(120f))
    }
}

/** Dark teal sentence followed by a teal highlight, as in Onboarding 2 and 3. */
@Composable
private fun TwoToneText(first: String, highlight: String) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = colors.tertiary)) { append(first) }
            withStyle(SpanStyle(color = colors.primary)) { append(highlight) }
        },
        style = MaterialTheme.typography.headlineMedium,
    )
}
