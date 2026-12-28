package com.utilitytrail.app.feature.privacy

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.utilitytrail.app.BuildConfig
import com.utilitytrail.app.R
import com.utilitytrail.app.core.designsystem.component.AppScaffold
import com.utilitytrail.app.core.designsystem.component.ScreenColumn
import com.utilitytrail.app.core.designsystem.theme.UtilityTrailTheme

/** The terms in docs/terms.md, in short form and readable offline. Keep the two in step. */
@Composable
fun TermsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppScaffold(title = stringResource(R.string.terms_title), onBack = onBack, modifier = modifier) { innerPadding ->
        ScreenColumn(innerPadding) {
            Summary(R.string.terms_headline, R.string.terms_summary)
            Section(
                R.string.terms_using,
                R.string.terms_games to R.string.terms_games_body,
                R.string.terms_access to R.string.terms_access_body,
                *only(BuildConfig.ESSENTIAL_KEY, R.string.space_title to R.string.terms_space_body),
                R.string.terms_changes_in_system to R.string.terms_changes_in_system_body,
            )
            Section(
                R.string.privacy_more,
                R.string.terms_license to R.string.terms_license_body,
                *only(BuildConfig.SELF_UPDATE, R.string.privacy_updates to R.string.terms_updates_body),
                R.string.terms_warranty to R.string.terms_warranty_body,
                R.string.terms_independent to R.string.terms_independent_body,
                R.string.privacy_changes to R.string.terms_changes_body,
            )
            LastUpdated()
        }
    }
}

@PreviewLightDark
@Composable
private fun TermsScreenPreview() {
    UtilityTrailTheme {
        TermsScreen(onBack = {})
    }
}
