package com.tuonome.magnetometalli

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/**
 * Legal information is bundled for offline access. Production release requires
 * the publisher name, privacy contact and a public HTTPS policy URL.
 * Not a substitute for Google Play's Data Safety declarations.
 */
@Composable
fun PrivacyInformationScreen(
    padding: PaddingValues,
    onBack: () -> Unit,
    onPublicPolicy: () -> Unit,
    onSupport: () -> Unit,
    onGooglePrivacy: () -> Unit
) {
    val configured = BuildConfig.PRIVACY_CONTROLLER_NAME.isNotBlank() &&
        BuildConfig.PRIVACY_CONTACT_EMAIL.isNotBlank() &&
        BuildConfig.PRIVACY_POLICY_URL.startsWith("https://")

    Column(
        modifier = Modifier.fillMaxSize().padding(padding)
            .verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        OutlinedButton(onClick = onBack) { Text(stringResource(R.string.legal_back)) }
        Text(stringResource(R.string.legal_privacy_policy), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.legal_updated), style = MaterialTheme.typography.labelMedium)
        if (!configured) {
            Text(
                stringResource(R.string.legal_unpublished_warning),
                color = MaterialTheme.colorScheme.error
            )
        }
        LegalSection(R.string.legal_controller_title, R.string.legal_controller_body)
        Text(
            stringResource(
                R.string.legal_controller_value,
                BuildConfig.PRIVACY_CONTROLLER_NAME.ifBlank { stringResource(R.string.legal_missing_value) },
                BuildConfig.PRIVACY_CONTACT_EMAIL.ifBlank { stringResource(R.string.legal_missing_value) }
            ),
            style = MaterialTheme.typography.bodyMedium
        )
        LegalSection(R.string.legal_local_title, R.string.legal_local_body)
        LegalSection(R.string.legal_permissions_title, R.string.legal_permissions_body)
        LegalSection(R.string.legal_ads_title, R.string.legal_ads_body)
        LegalSection(R.string.legal_purchase_title, R.string.legal_purchase_body)
        LegalSection(R.string.legal_legal_basis_title, R.string.legal_legal_basis_body)
        LegalSection(R.string.legal_retention_title, R.string.legal_retention_body)
        LegalSection(R.string.legal_rights_title, R.string.legal_rights_body)
        LegalSection(R.string.legal_transfers_title, R.string.legal_transfers_body)
        LegalSection(R.string.legal_children_title, R.string.legal_children_body)
        LegalSection(R.string.legal_changes_title, R.string.legal_changes_body)
        HorizontalDivider()
        if (configured) {
            OutlinedButton(onClick = onPublicPolicy, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.legal_public_policy))
            }
        }
        OutlinedButton(onClick = onSupport, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.legal_contact_support))
        }
        OutlinedButton(onClick = onGooglePrivacy, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.legal_google_privacy))
        }
    }
}

@Composable
fun LegalAboutScreen(
    padding: PaddingValues,
    onBack: () -> Unit,
    onSupport: () -> Unit,
    onSource: () -> Unit,
    onPurchaseHelp: () -> Unit,
    onLicenses: () -> Unit,
    onPermissions: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(padding)
            .verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        OutlinedButton(onClick = onBack) { Text(stringResource(R.string.legal_back)) }
        Text(stringResource(R.string.legal_about), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.legal_app_version, BuildConfig.VERSION_NAME))
        Text(stringResource(R.string.legal_package_name, BuildConfig.APPLICATION_ID))
        Text(stringResource(R.string.legal_sensor_notice))
        HorizontalDivider()
        LegalSection(R.string.legal_purchase_terms_title, R.string.legal_purchase_terms_body)
        OutlinedButton(onClick = onPurchaseHelp) { Text(stringResource(R.string.legal_purchase_help)) }
        HorizontalDivider()
        LegalSection(R.string.legal_permissions_title, R.string.legal_permissions_body)
        OutlinedButton(onClick = onPermissions) { Text(stringResource(R.string.legal_app_permissions)) }
        HorizontalDivider()
        LegalSection(R.string.legal_third_party_title, R.string.legal_third_party_body)
        OutlinedButton(onClick = onLicenses) { Text(stringResource(R.string.legal_oss_license)) }
        HorizontalDivider()
        OutlinedButton(onClick = onSupport) { Text(stringResource(R.string.legal_contact_support)) }
        OutlinedButton(onClick = onSource) { Text(stringResource(R.string.legal_source_project)) }
    }
}

@Composable
private fun LegalSection(titleRes: Int, bodyRes: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(stringResource(titleRes), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(bodyRes), style = MaterialTheme.typography.bodyMedium)
    }
}
