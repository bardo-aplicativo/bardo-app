package app.bardo.ui.onboarding

import org.jetbrains.compose.resources.DrawableResource

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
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
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*
import app.bardo.ui.components.BardoPrimaryButton
import kotlinx.coroutines.launch

private const val PAGE_COUNT = 3

/**
 * Figma "Onboarding 1 to 3". Only the "Avançar" button, at the bottom right, moves on (decided on
 * 2026-12-03): swiping sideways and tapping anywhere no longer do. After the third page comes
 * "Vamos começar". The button is the app's yellow pill ([BardoPrimaryButton]), as wide as its text.
 */
@Composable
fun OnboardingScreen(onFinished: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { PAGE_COUNT })
    val scope = rememberCoroutineScope()
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = false,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            when (page) {
                0 -> OnboardingPage(mascot = Res.drawable.img_mascot_lute) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(21.dp)) {
                        Text(
                            text = stringResource(Res.string.onboarding_1_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            textAlign = TextAlign.Center,
                        )
                        Image(
                            painter = painterResource(Res.drawable.img_logo_color),
                            contentDescription = stringResource(Res.string.logo_description),
                            modifier = Modifier.widthIn(max = 244.dp).fillMaxWidth(),
                        )
                    }
                }
                1 -> OnboardingPage(mascot = Res.drawable.img_mascot_lute) {
                    TwoToneText(stringResource(Res.string.onboarding_2_title) + "\n", stringResource(Res.string.onboarding_2_highlight))
                }
                else -> OnboardingPage(mascot = Res.drawable.img_mascot_open_arms) {
                    TwoToneText(stringResource(Res.string.onboarding_3_title) + " ", stringResource(Res.string.onboarding_3_highlight))
                }
            }
        }
        BardoPrimaryButton(
            text = stringResource(Res.string.onboarding_next),
            onClick = {
                val next = pagerState.currentPage + 1
                if (next < PAGE_COUNT) scope.launch { pagerState.animateScrollToPage(next) } else onFinished()
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(end = 24.dp, bottom = 32.dp)
                .width(160.dp),
        )
    }
}

/**
 * One page: text near the top, the pigeon below. Weights follow the Figma frame (917 dp tall):
 * text starts at 210, pigeon from 422 to 755.
 */
@Composable
private fun OnboardingPage(mascot: DrawableResource, text: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(210f))
        Box(Modifier.weight(212f).widthIn(max = 380.dp).fillMaxWidth(), contentAlignment = Alignment.TopCenter) { text() }
        Image(
            painter = painterResource(mascot),
            contentDescription = stringResource(Res.string.mascot_description),
            modifier = Modifier.weight(333f),
        )
        Spacer(Modifier.weight(162f))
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
        style = MaterialTheme.typography.headlineSmall,
        textAlign = TextAlign.Center,
    )
}
