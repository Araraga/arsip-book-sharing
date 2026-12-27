@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.arsip.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.arsip.R
import com.example.arsip.data.IndonesianCity
import com.example.arsip.ui.components.arsipTextFieldColors
import com.example.arsip.ui.theme.*

@Composable
fun AuthScreen(
    onAuthed: () -> Unit,
    vm: AuthViewModel = hiltViewModel()
) {
    LaunchedEffect(vm.isRegister) {
        if (vm.isRegister) {
            vm.preloadCities()
        }
    }

    AuthContent(
        isRegister = vm.isRegister,
        email = vm.email,
        pass = vm.pass,
        name = vm.name,
        phoneNumber = vm.phoneNumber,
        cityQuery = vm.cityQuery,
        selectedCity = vm.selectedCity,
        citySuggestions = vm.citySuggestions,
        loadingCities = vm.loadingCities,
        cityLoadError = vm.cityLoadError,
        busy = vm.busy,
        error = vm.error,
        onModeChange = { registerMode ->
            vm.isRegister = registerMode
            vm.error = null
        },
        onEmail = { vm.email = it },
        onPass = { vm.pass = it },
        onName = { vm.name = it },
        onPhoneNumber = { vm.phoneNumber = it },
        onCityQueryChange = { vm.onCityQueryChange(it) },
        onCitySelected = { vm.onCitySelected(it) },
        onSubmit = { vm.submit(onAuthed) },
        onGuest = { vm.guest(onAuthed) }
    )
}

@Composable
private fun AuthContent(
    isRegister: Boolean,
    email: String,
    pass: String,
    name: String,
    phoneNumber: String,
    cityQuery: String,
    selectedCity: IndonesianCity?,
    citySuggestions: List<IndonesianCity>,
    loadingCities: Boolean,
    cityLoadError: String?,
    busy: Boolean,
    error: String?,
    onModeChange: (Boolean) -> Unit,
    onEmail: (String) -> Unit,
    onPass: (String) -> Unit,
    onName: (String) -> Unit,
    onPhoneNumber: (String) -> Unit,
    onCityQueryChange: (String) -> Unit,
    onCitySelected: (IndonesianCity) -> Unit,
    onSubmit: () -> Unit,
    onGuest: () -> Unit
) {
    var passwordVisible by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCanvas)
    ) {
        // Subtle editorial top gradient accent
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            BrandPrimarySoft,
                            BgCanvas
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            // Brand Mark
            Surface(
                modifier = Modifier
                    .size(76.dp)
                    .shadow(12.dp, RoundedCornerShape(22.dp), spotColor = BrandPrimary.copy(alpha = 0.25f)),
                shape = RoundedCornerShape(22.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, BorderLight)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(14.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo),
                        contentDescription = "Logo Arsip",
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = if (isRegister) "Buat Akun Baru" else "Selamat Datang",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isRegister)
                    "Bergabung dan berbagi buku di kotamu"
                else
                    "Masuk untuk menjelajahi buku di sekitarmu",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Segmented Pill Switcher (Login / Register)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = SurfaceSubtle,
                border = BorderStroke(1.dp, BorderLight)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp)
                ) {
                    ModeTab(
                        title = "Masuk",
                        selected = !isRegister,
                        onClick = { if (!busy) onModeChange(false) },
                        modifier = Modifier.weight(1f)
                    )
                    ModeTab(
                        title = "Daftar",
                        selected = isRegister,
                        onClick = { if (!busy) onModeChange(true) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Form Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(8.dp, RoundedCornerShape(24.dp), spotColor = Color.Black.copy(alpha = 0.06f)),
                shape = RoundedCornerShape(24.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, BorderLight)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AnimatedVisibility(visible = error != null) {
                        error?.let {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = StatusUnavailableBg
                            ) {
                                Text(
                                    text = it,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = StatusUnavailableText,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }

                    if (isRegister) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = onName,
                            label = { Text("Nama Lengkap") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = BrandPrimary) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            enabled = !busy,
                            shape = RoundedCornerShape(14.dp),
                            colors = arsipTextFieldColors()
                        )
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = onEmail,
                        label = { Text("Email") },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = BrandPrimary) },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        enabled = !busy,
                        shape = RoundedCornerShape(14.dp),
                        colors = arsipTextFieldColors()
                    )

                    OutlinedTextField(
                        value = pass,
                        onValueChange = onPass,
                        label = { Text("Kata Sandi") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = BrandPrimary) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        enabled = !busy,
                        shape = RoundedCornerShape(14.dp),
                        colors = arsipTextFieldColors(),
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                    contentDescription = if (passwordVisible) "Sembunyikan" else "Tampilkan",
                                    tint = TextSecondary
                                )
                            }
                        }
                    )

                    if (isRegister) {
                        OutlinedTextField(
                            value = phoneNumber,
                            onValueChange = onPhoneNumber,
                            label = { Text("Nomor WhatsApp") },
                            placeholder = { Text("08123456789") },
                            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = BrandPrimary) },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            enabled = !busy,
                            shape = RoundedCornerShape(14.dp),
                            colors = arsipTextFieldColors()
                        )

                        // Indonesian City Autocomplete (Only selectable from API list)
                        Column(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = cityQuery,
                                onValueChange = onCityQueryChange,
                                label = { Text("Kota / Kabupaten (Indonesia)") },
                                placeholder = { Text("Ketik nama kota, mis. Bandung") },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.LocationCity,
                                        contentDescription = null,
                                        tint = if (selectedCity != null) StatusAvailableText else BrandPrimary
                                    )
                                },
                                trailingIcon = {
                                    when {
                                        loadingCities -> CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = BrandPrimary
                                        )
                                        selectedCity != null -> Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = "Kota terpilih",
                                            tint = StatusAvailableText
                                        )
                                    }
                                },
                                supportingText = {
                                    Text(
                                        text = when {
                                            cityLoadError != null -> cityLoadError
                                            selectedCity != null -> "Kota terverifikasi: ${selectedCity.displayName}"
                                            else -> "Ketik dan pilih kota dari daftar yang muncul"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when {
                                            cityLoadError != null -> StatusUnavailableText
                                            selectedCity != null -> StatusAvailableText
                                            else -> TextSecondary
                                        }
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                enabled = !busy,
                                shape = RoundedCornerShape(14.dp),
                                colors = arsipTextFieldColors()
                            )

                            if (citySuggestions.isNotEmpty() && selectedCity == null) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = BgCanvas,
                                    border = BorderStroke(1.dp, BorderLight)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 220.dp)
                                            .verticalScroll(rememberScrollState())
                                    ) {
                                        citySuggestions.forEachIndexed { idx, city ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onCitySelected(city) }
                                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    Icons.Default.LocationCity,
                                                    contentDescription = null,
                                                    tint = BrandPrimary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column(Modifier.weight(1f)) {
                                                    Text(
                                                        text = city.name,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = TextPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = city.provinceName,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = TextSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            if (idx < citySuggestions.lastIndex) {
                                                HorizontalDivider(color = BorderLight)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = onSubmit,
                        enabled = !busy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary)
                    ) {
                        if (busy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = Color.White
                            )
                        } else {
                            Text(
                                text = if (isRegister) "Daftar Sekarang" else "Masuk",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (!isRegister) {
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedButton(
                    onClick = onGuest,
                    enabled = !busy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = SurfaceWhite,
                        contentColor = TextSecondary
                    )
                ) {
                    Text(
                        "Masuk Sebagai Tamu",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ModeTab(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) SurfaceWhite else Color.Transparent,
        shadowElevation = if (selected) 2.dp else 0.dp
    ) {
        Box(
            modifier = Modifier.padding(vertical = 11.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) BrandPrimary else TextSecondary
            )
        }
    }
}
