package com.example.ui.screens

import android.Manifest
import android.net.Uri
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.CalendarContract
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.*
import com.example.data.database.MemoryNote
import com.example.data.database.ScheduledTask
import com.example.ui.theme.*
import com.example.ui.viewmodel.AssistantState
import com.example.ui.viewmodel.JarvisViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.sin

// Main Navigation Routing
@Composable
fun JarvisApp(viewModel: JarvisViewModel) {
    val navController = rememberNavController()
    val onboardingCompleted by viewModel.onboardingCompleted.collectAsState()

    // Select initial screen depending on configuration
    val startDestination = if (onboardingCompleted) "splash" else "splash"

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = Modifier.fillMaxSize().background(SpaceNavyDark)
    ) {
        composable("splash") {
            SplashScreen(navController, viewModel)
        }
        composable("onboarding") {
            OnboardingScreen(navController, viewModel)
        }
        composable("login") {
            LoginScreen(navController, viewModel)
        }
        composable("main") {
            MainContainerScreen(navController, viewModel)
        }
    }
}

// ==========================================
// 1. SPLASH SCREEN: Pulsating Arc Core & Fade-in
// ==========================================
@Composable
fun SplashScreen(navController: NavController, viewModel: JarvisViewModel) {
    val scope = rememberCoroutineScope()
    var startAnimation by remember { mutableStateOf(false) }
    val onboardingCompleted by viewModel.onboardingCompleted.collectAsState()

    val pulseScale by animateFloatAsState(
        targetValue = if (startAnimation) 1.1f else 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val fadeAlpha by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0f,
        animationSpec = tween(1500, easing = EaseInOutQuart),
        label = "fade"
    )

    LaunchedEffect(Unit) {
        startAnimation = true
        delay(2500)
        if (onboardingCompleted) {
            navController.navigate("main") {
                popUpTo("splash") { inclusive = true }
            }
        } else {
            navController.navigate("onboarding") {
                popUpTo("splash") { inclusive = true }
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize().background(SpaceNavyDark),
        contentAlignment = Alignment.Center
    ) {
        // Futuristic background matrix lines
        Canvas(modifier = Modifier.fillMaxSize().alpha(0.15f)) {
            val steps = 15
            val xStep = size.width / steps
            for (i in 0..steps) {
                drawLine(
                    color = CyberCyan,
                    start = Offset(i * xStep, 0f),
                    end = Offset(i * xStep, size.height),
                    strokeWidth = 1f
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.alpha(fadeAlpha)
        ) {
            // Glowing Arc Reactor Visualizer
            Box(
                modifier = Modifier
                    .size(160.dp)
                    .scale(pulseScale)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(GlowingCyan.copy(alpha = 0.3f), Color.Transparent),
                                radius = size.minDimension / 1.5f
                            )
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                ArcReactorCanvas(state = AssistantState.PROCESSING, speedMultiplier = 0.8f)
            }

            Spacer(modifier = Modifier.height(40.dp))

            Text(
                text = "Neco",
                color = CyberCyan,
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 4.sp,
                style = MaterialTheme.typography.headlineLarge
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "SYNTHETIC SYSTEM CORE ONLINE",
                color = CyberBlue,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 2.sp,
                modifier = Modifier.alpha(0.7f)
            )
        }
    }
}

// ==========================================
// 2. ONBOARDING SCREEN: Slide Transitions
// ==========================================
@Composable
fun OnboardingScreen(navController: NavController, viewModel: JarvisViewModel) {
    var step by remember { mutableStateOf(1) }
    val scope = rememberCoroutineScope()

    val formName by viewModel.formName.collectAsState()
    val formAge by viewModel.formAge.collectAsState()
    val formOccupation by viewModel.formOccupation.collectAsState()
    val formCountry by viewModel.formCountry.collectAsState()
    val formScreenTime by viewModel.formScreenTime.collectAsState()

    // Radial background glow
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceNavyDark)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(CyberMutedBlue.copy(alpha = 0.2f), Color.Transparent),
                        center = Offset(size.width, 0f),
                        radius = size.maxDimension / 2f
                    )
                )
            }
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().navigationBarsPadding().statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Indicator
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MATRIX REGISTRATION",
                    color = CyberCyan,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
                Text(
                    text = "$step / 4",
                    color = CyberBlue,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 14.sp
                )
            }

            LinearProgressIndicator(
                progress = { step.toFloat() / 4f },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).clip(CircleShape),
                color = CyberCyan,
                trackColor = CyberMutedBlue.copy(alpha = 0.3f)
            )

            Spacer(modifier = Modifier.height(40.dp))

            // Body Area with animated layout
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        if (targetState > initialState) {
                            (slideInHorizontally { width -> width } + fadeIn()).togetherWith(
                                slideOutHorizontally { width -> -width } + fadeOut())
                        } else {
                            (slideInHorizontally { width -> -width } + fadeIn()).togetherWith(
                                slideOutHorizontally { width -> width } + fadeOut())
                        }
                    },
                    label = "onboard_steps"
                ) { currentStep ->
                    when (currentStep) {
                        1 -> OnboardingStepOne(formName) { viewModel.formName.value = it }
                        2 -> OnboardingStepTwo(formAge, formOccupation) { age, occ ->
                            viewModel.formAge.value = age
                            viewModel.formOccupation.value = occ
                        }
                        3 -> OnboardingStepThree(formCountry, formScreenTime) { country, screen ->
                            viewModel.formCountry.value = country
                            viewModel.formScreenTime.value = screen
                        }
                        4 -> OnboardingStepFour(formName, formOccupation, formCountry)
                    }
                }
            }

            // Bottom Buttons
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (step > 1) {
                    OutlinedButton(
                        onClick = { step-- },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberCyan),
                        border = BorderStroke(1.dp, CyberCyan),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("BACK", fontFamily = FontFamily.Monospace)
                    }
                } else {
                    Spacer(modifier = Modifier.width(80.dp))
                }

                Button(
                    onClick = {
                        if (step < 4) {
                            step++
                        } else {
                            // Onboarding completed, transition to login page first to fulfill "options for Google Sign-In"
                            navController.navigate("login") {
                                popUpTo("onboarding") { inclusive = true }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = SpaceNavyDark),
                    shape = RoundedCornerShape(8.dp),
                    enabled = when (step) {
                        1 -> formName.isNotBlank()
                        2 -> formAge.isNotBlank() && formOccupation.isNotBlank()
                        3 -> formCountry.isNotBlank()
                        else -> true
                    }
                ) {
                    Text(
                        text = if (step == 4) "INITIALIZE CORE" else "NEXT",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun OnboardingStepOne(name: String, onNameChange: (String) -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = Icons.Default.Person,
            contentDescription = "User icon",
            tint = CyberCyan,
            modifier = Modifier.size(80.dp).padding(bottom = 16.dp)
        )
        Text(
            text = "WHO IS THE MASTER?",
            color = White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Tell Neco how to address you.",
            color = MutedGray,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 12.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))
        
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text("Enter Your Name", color = CyberCyan) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyberCyan,
                unfocusedBorderColor = CyberMutedBlue,
                unfocusedLabelColor = CyberMutedBlue,
                focusedTextColor = White,
                unfocusedTextColor = White
            ),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )
    }
}

@Composable
fun OnboardingStepTwo(age: String, occupation: String, onChange: (String, String) -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = Icons.Default.Work,
            contentDescription = "Occupation icon",
            tint = CyberCyan,
            modifier = Modifier.size(80.dp).padding(bottom = 16.dp)
        )
        Text(
            text = "OCCUPATION MATRIX ID",
            color = White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Provide your age and professional profile.",
            color = MutedGray,
            fontSize = 14.sp,
            modifier = Modifier.padding(vertical = 8.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = age,
            onValueChange = { onChange(it, occupation) },
            label = { Text("User Age", color = CyberCyan) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyberCyan,
                unfocusedBorderColor = CyberMutedBlue,
                focusedTextColor = White,
                unfocusedTextColor = White
            ),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = occupation,
            onValueChange = { onChange(age, it) },
            label = { Text("Job Title / Student Designation", color = CyberCyan) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyberCyan,
                unfocusedBorderColor = CyberMutedBlue,
                focusedTextColor = White,
                unfocusedTextColor = White
            ),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )
    }
}

@Composable
fun OnboardingStepThree(country: String, screenTime: Float, onChange: (String, Float) -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = Icons.Default.Smartphone,
            contentDescription = "Smartphone Screen Time",
            tint = CyberCyan,
            modifier = Modifier.size(80.dp).padding(bottom = 16.dp)
        )
        Text(
            text = "SECTOR LOGISTIC PROFILE",
            color = White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Select residence geo-matrix and target screen metrics.",
            color = MutedGray,
            fontSize = 14.sp,
            modifier = Modifier.padding(vertical = 8.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = country,
            onValueChange = { onChange(it, screenTime) },
            label = { Text("Country of Residence", color = CyberCyan) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyberCyan,
                unfocusedBorderColor = CyberMutedBlue,
                focusedTextColor = White,
                unfocusedTextColor = White
            ),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(30.dp))

        Text(
            text = "AVERAGE DAILY PHONE USAGE: ${"%.1f".format(screenTime)} HOURS",
            color = CyberCyan,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )

        Slider(
            value = screenTime,
            onValueChange = { onChange(country, it) },
            valueRange = 0f..24f,
            steps = 24,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            colors = SliderDefaults.colors(
                thumbColor = CyberCyan,
                activeTrackColor = CyberCyan,
                inactiveTrackColor = CyberMutedBlue.copy(alpha = 0.5f)
            )
        )
    }
}

@Composable
fun OnboardingStepFour(name: String, occupation: String, country: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = Icons.Default.Security,
            contentDescription = "Security core initialized",
            tint = CyberCyan,
            modifier = Modifier.size(80.dp).padding(bottom = 16.dp)
        )
        Text(
            text = "CORE SYNAPSES ALIGNED",
            color = CyberGreen,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Neco is parsing user bio-signature:",
            color = MutedGray,
            fontSize = 14.sp,
            modifier = Modifier.padding(vertical = 8.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .background(SpaceCardNavy, RoundedCornerShape(12.dp))
                .border(BorderStroke(1.dp, CyberCyan.copy(alpha = 0.3f)), RoundedCornerShape(12.dp))
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row {
                    Text("MASTER:  ", color = CyberBlue, fontFamily = FontFamily.Monospace)
                    Text(name, color = White, fontWeight = FontWeight.Bold)
                }
                Row {
                    Text("PROFILE: ", color = CyberBlue, fontFamily = FontFamily.Monospace)
                    Text(occupation, color = White)
                }
                Row {
                    Text("SECTOR:  ", color = CyberBlue, fontFamily = FontFamily.Monospace)
                    Text(country, color = White)
                }
                Row {
                    Text("STATUS:  ", color = CyberGreen, fontFamily = FontFamily.Monospace)
                    Text("FULLY INTEGRATED", color = CyberGreen, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ==========================================
// 3. LOGIN PAGE: Sleek inputs, Google & Email mockup
// ==========================================
@Composable
fun LoginScreen(navController: NavController, viewModel: JarvisViewModel) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceNavyDark)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(CyberMutedBlue.copy(alpha = 0.15f), Color.Transparent),
                        center = Offset(0f, size.height),
                        radius = size.maxDimension * 0.7f
                    )
                )
            }
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "SECURE LOG IN",
                color = CyberCyan,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 2.sp
            )
            
            Text(
                text = "Authenticate to sync artificial intelligence structures.",
                color = MutedGray,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp, bottom = 32.dp)
            )

            // Email Field
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Security Email Identifier", color = CyberCyan) },
                leadingIcon = { Icon(Icons.Default.Email, contentDescription = "", tint = CyberBlue) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyberCyan,
                    unfocusedBorderColor = CyberMutedBlue,
                    focusedTextColor = White,
                    unfocusedTextColor = White
                ),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Password Field
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Encryption Password", color = CyberCyan) },
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = "", tint = CyberBlue) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyberCyan,
                    unfocusedBorderColor = CyberMutedBlue,
                    focusedTextColor = White,
                    unfocusedTextColor = White
                ),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Login Button
            Button(
                onClick = {
                    if (email.isNotBlank() && password.length >= 4) {
                        viewModel.completeOnboarding() // complete
                        navController.navigate("main") {
                            popUpTo("login") { inclusive = true }
                        }
                    } else {
                        Toast.makeText(context, "Please enter valid email and password (min 4 chars)", Toast.LENGTH_SHORT).show()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = SpaceNavyDark),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).padding(horizontal = 8.dp)
            ) {
                Text("AUTHENTICATE MATRIX", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Divider
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = CyberMutedBlue.copy(alpha = 0.5f))
                Text(" OR ", color = MutedGray, fontSize = 11.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(horizontal = 8.dp))
                HorizontalDivider(modifier = Modifier.weight(1f), color = CyberMutedBlue.copy(alpha = 0.5f))
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Google Sign In Mock
            OutlinedButton(
                onClick = {
                    Toast.makeText(context, "Google Authenticator initialized! Verified Shenol F.", Toast.LENGTH_SHORT).show()
                    viewModel.completeOnboarding()
                    navController.navigate("main") {
                        popUpTo("login") { inclusive = true }
                    }
                },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                border = BorderStroke(1.dp, CyberBlue),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).padding(horizontal = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Android, // Represents Google flow
                        contentDescription = "Google",
                        tint = CyberBlue,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text("SIGN IN WITH GOOGLE", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ==========================================
// 4. MAIN CONTAINER: Multi-tab layout (M3 NavigationBar)
// ==========================================
@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun MainContainerScreen(navController: NavController, viewModel: JarvisViewModel) {
    var selectedTab by remember { mutableStateOf(0) }
    val assistantState by viewModel.assistantState.collectAsState()
    val speechTrigger by viewModel.speechTriggerFlow.collectAsState()
    val language by viewModel.language.collectAsState()
    val speechRate by viewModel.speechRate.collectAsState()
    val speechPitch by viewModel.speechPitch.collectAsState()

    val context = LocalContext.current
    var isTtsReady by remember { mutableStateOf(false) }
    var ttsEngine by remember { mutableStateOf<com.example.ui.tts.JarvisTts?>(null) }

    // Initialize TTS
    DisposableEffect(Unit) {
        val tts = com.example.ui.tts.JarvisTts(context) { success ->
            isTtsReady = success
            if (success) {
                // Initial greeting on login!
                viewModel.requestJarvisGreeting()
            }
        }
        ttsEngine = tts
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    // Capture morning alarm incoming intent action!
    val act = context as? com.example.MainActivity
    LaunchedEffect(act?.intent?.action) {
        if (act?.intent?.action == com.example.data.receiver.JarvisAutomationReceiver.ACTION_MORNING_ALARM) {
            viewModel.handleMorningAlarmTriggered()
            act.intent.action = null // consume it
        }
    }

    // Actively watch speech requests from ViewModel
    LaunchedEffect(speechTrigger, isTtsReady) {
        val textToSpeak = speechTrigger
        if (textToSpeak != null && isTtsReady) {
            ttsEngine?.speak(
                text = textToSpeak,
                languageCode = language,
                speed = speechRate,
                pitch = speechPitch,
                onSpeakStart = { viewModel.setAssistantState(AssistantState.SPEAKING) },
                onSpeakDone = { viewModel.setAssistantState(AssistantState.IDLE) }
            )
            viewModel.clearSpeechTrigger()
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = SpaceCardNavy,
                tonalElevation = 8.dp,
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(if (selectedTab == 0) Icons.Filled.Adjust else Icons.Outlined.Adjust, contentDescription = "Console", tint = if (selectedTab == 0) CyberCyan else MutedGray) },
                    label = { Text("Neco", color = if (selectedTab == 0) CyberCyan else MutedGray, fontSize = 10.sp, fontFamily = FontFamily.Monospace) },
                    colors = NavigationBarItemDefaults.colors(indicatorColor = CyberMutedBlue.copy(alpha = 0.3f))
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(if (selectedTab == 1) Icons.Filled.DateRange else Icons.Outlined.DateRange, contentDescription = "Schedule", tint = if (selectedTab == 1) CyberCyan else MutedGray) },
                    label = { Text("SCHEDULE", color = if (selectedTab == 1) CyberCyan else MutedGray, fontSize = 10.sp, fontFamily = FontFamily.Monospace) },
                    colors = NavigationBarItemDefaults.colors(indicatorColor = CyberMutedBlue.copy(alpha = 0.3f))
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(if (selectedTab == 2) Icons.Filled.Memory else Icons.Outlined.Memory, contentDescription = "Memory", tint = if (selectedTab == 2) CyberCyan else MutedGray) },
                    label = { Text("MEMORIES", color = if (selectedTab == 2) CyberCyan else MutedGray, fontSize = 10.sp, fontFamily = FontFamily.Monospace) },
                    colors = NavigationBarItemDefaults.colors(indicatorColor = CyberMutedBlue.copy(alpha = 0.3f))
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(if (selectedTab == 3) Icons.Filled.Settings else Icons.Outlined.Settings, contentDescription = "Settings", tint = if (selectedTab == 3) CyberCyan else MutedGray) },
                    label = { Text("CONFIG", color = if (selectedTab == 3) CyberCyan else MutedGray, fontSize = 10.sp, fontFamily = FontFamily.Monospace) },
                    colors = NavigationBarItemDefaults.colors(indicatorColor = CyberMutedBlue.copy(alpha = 0.3f))
                )
            }
        },
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        // Fade in screen switching content
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (selectedTab) {
                0 -> ConsoleTabScreen(viewModel)
                1 -> ScheduleTabScreen(viewModel)
                2 -> MemoriesTabScreen(viewModel)
                3 -> ConfigTabScreen(viewModel)
            }
        }
    }
}

// ==========================================
// 4-A. CONSOLE TAB: Arc Reactor, Mic, & Output
// ==========================================
@Composable
fun ConsoleTabScreen(viewModel: JarvisViewModel) {
    val assistantState by viewModel.assistantState.collectAsState()
    val responseText by viewModel.assistantResponseText.collectAsState()
    val userName by viewModel.userName.collectAsState()
    
    var manualInputText by remember { mutableStateOf("") }
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current

    // Set up Speech Recognition Listener launcher
    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val results = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spokenText = results?.firstOrNull() ?: ""
            if (spokenText.isNotEmpty()) {
                viewModel.processVoiceCommand(spokenText)
            }
        }
        viewModel.setAssistantState(AssistantState.IDLE)
    }

    // Audio Permission Launcher
    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            // Launch SpeechRecognizer
            viewModel.setAssistantState(AssistantState.LISTENING)
            try {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Instruct J.A.R.V.I.S. now...")
                }
                speechLauncher.launch(intent)
            } catch (e: Exception) {
                Toast.makeText(context, "Speech-to-text engine not available on this device.", Toast.LENGTH_SHORT).show()
                viewModel.setAssistantState(AssistantState.IDLE)
            }
        } else {
            Toast.makeText(context, "Microphone permission required for vocal control.", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceNavyDark)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Master Label Status Row
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "MASTER STATUS: ONLINE",
                    color = CyberGreen,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = userName.uppercase(Locale.getDefault()),
                    color = White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace
                )
            }
            
            // Dynamic assistant mode pill
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        when (assistantState) {
                            AssistantState.IDLE -> CyberMutedBlue.copy(alpha = 0.2f)
                            AssistantState.LISTENING -> CyberCyan.copy(alpha = 0.15f)
                            AssistantState.PROCESSING -> CyberOrange.copy(alpha = 0.15f)
                            AssistantState.SPEAKING -> CyberBlue.copy(alpha = 0.15f)
                        }
                    )
                    .border(
                        BorderStroke(
                            1.dp,
                            when (assistantState) {
                                AssistantState.IDLE -> CyberMutedBlue
                                AssistantState.LISTENING -> CyberCyan
                                AssistantState.PROCESSING -> CyberOrange
                                AssistantState.SPEAKING -> CyberBlue
                            }
                        ),
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = assistantState.name,
                    color = when (assistantState) {
                        AssistantState.IDLE -> MutedGray
                        AssistantState.LISTENING -> CyberCyan
                        AssistantState.PROCESSING -> CyberOrange
                        AssistantState.SPEAKING -> CyberBlue
                    },
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Center Area: Interactive Arc Reactor core
        Box(
            modifier = Modifier
                .size(240.dp)
                .drawBehind {
                    // Back radial blue grid aura glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                when (assistantState) {
                                    AssistantState.IDLE -> CyberBlue.copy(alpha = 0.2f)
                                    AssistantState.LISTENING -> CyberCyan.copy(alpha = 0.35f)
                                    AssistantState.PROCESSING -> CyberOrange.copy(alpha = 0.35f)
                                    AssistantState.SPEAKING -> CyberCyan.copy(alpha = 0.4f)
                                },
                                Color.Transparent
                            ),
                            radius = size.minDimension / 1.3f
                        )
                    )
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                },
            contentAlignment = Alignment.Center
        ) {
            ArcReactorCanvas(
                state = assistantState,
                speedMultiplier = when (assistantState) {
                    AssistantState.IDLE -> 1.0f
                    AssistantState.LISTENING -> 2.0f
                    AssistantState.PROCESSING -> 4.5f
                    AssistantState.SPEAKING -> 2.5f
                }
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        // Vocal transcripts output pane
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .background(SpaceCardNavy, RoundedCornerShape(12.dp))
                .border(BorderStroke(1.dp, CyberMutedBlue.copy(alpha = 0.5f)), RoundedCornerShape(12.dp))
                .padding(16.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CORE SYNAPSE TRANSCRIPT",
                        color = CyberBlue,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.Default.Chat,
                        contentDescription = "Chat",
                        tint = CyberCyan.copy(alpha = 0.7f),
                        modifier = Modifier.size(12.dp)
                    )
                }
                
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    item {
                        Text(
                            text = responseText,
                            color = White,
                            fontSize = 14.sp,
                            fontFamily = FontFamily.SansSerif,
                            lineHeight = 20.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Manual Text Entry command panel
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = manualInputText,
                onValueChange = { manualInputText = it },
                placeholder = { Text("Command J.A.R.V.I.S. via text...", color = MutedGray, fontSize = 13.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyberCyan,
                    unfocusedBorderColor = CyberMutedBlue,
                    focusedTextColor = White,
                    unfocusedTextColor = White
                ),
                maxLines = 1,
                shape = RoundedCornerShape(10.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = {
                    if (manualInputText.isNotBlank()) {
                        viewModel.processVoiceCommand(manualInputText)
                        manualInputText = ""
                        keyboardController?.hide()
                    }
                },
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CyberCyan)
            ) {
                Icon(
                    imageVector = Icons.Default.Send,
                    contentDescription = "Send",
                    tint = SpaceNavyDark
                )
            }
        }
    }
}

// Custom Draw Canvas rendering responsive glowing rotating Arc Reactor
@Composable
fun ArcReactorCanvas(state: AssistantState, speedMultiplier: Float) {
    val infiniteTransition = rememberInfiniteTransition(label = "arc_infinite")
    
    // Rotating core rings degree values
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween((6000 / speedMultiplier).toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    // Breathing pulse scale values
    val breathingPulse by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathing"
    )

    // Fluid waveform animation value used in listening mode
    val waveOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "waveform"
    )

    Canvas(modifier = Modifier.fillMaxSize().scale(breathingPulse)) {
        val center = Offset(size.width / 2, size.height / 2)
        val radiusOuter = size.minDimension / 2.3f
        val radiusMiddle = size.minDimension / 3.0f
        val radiusInner = size.minDimension / 5.2f

        // 1. Draw outer neon grid boundary
        drawCircle(
            color = CyberCyan.copy(alpha = 0.15f),
            radius = radiusOuter,
            style = Stroke(width = 4f)
        )

        // 2. Draw rotating mechanical shards (rotating container)
        rotate(degrees = rotationAngle, pivot = center) {
            // Outer dashed selector circle
            drawCircle(
                color = CyberBlue,
                radius = radiusOuter - 10f,
                style = Stroke(
                    width = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 25f), 0f)
                )
            )

            // Dynamic core energy blocks (Iron Man arc geometry panels)
            val segments = 8
            val sweep = 360f / segments
            for (i in 0 until segments) {
                val startAngle = i * sweep + 5f
                val sweepAngle = sweep - 10f
                drawArc(
                    color = if (state == AssistantState.PROCESSING) CyberOrange else CyberCyan,
                    startAngle = startAngle,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = Offset(center.x - radiusMiddle, center.y - radiusMiddle),
                    size = androidx.compose.ui.geometry.Size(radiusMiddle * 2, radiusMiddle * 2),
                    style = Stroke(width = if (state == AssistantState.PROCESSING) 18f else 12f, cap = StrokeCap.Round)
                )
            }
        }

        // 3. Draw innermost reactor core
        drawCircle(
            color = when (state) {
                AssistantState.IDLE -> CyberCyan.copy(alpha = 0.15f)
                AssistantState.LISTENING -> CyberGreen.copy(alpha = 0.25f)
                AssistantState.PROCESSING -> CyberOrange.copy(alpha = 0.3f)
                AssistantState.SPEAKING -> CyberBlue.copy(alpha = 0.4f)
            },
            radius = radiusInner
        )
        
        drawCircle(
            color = when (state) {
                AssistantState.IDLE -> CyberCyan
                AssistantState.LISTENING -> CyberGreen
                AssistantState.PROCESSING -> CyberOrange
                AssistantState.SPEAKING -> CyberBlue
            },
            radius = radiusInner - 4f,
            style = Stroke(width = 4f)
        )

        // Draw center energy point
        drawCircle(
            color = Color.White,
            radius = 12f
        )

        // 4. Draw microphone reactive wave vectors (if state is LISTENING)
        if (state == AssistantState.LISTENING) {
            val wavePath = Path()
            val waveWidth = radiusOuter * 2
            val waveStartY = center.y
            wavePath.moveTo(center.x - radiusOuter, waveStartY)

            for (x in 0..100) {
                val progress = x / 100f
                val currentX = (center.x - radiusOuter) + (progress * waveWidth)
                // Sine equation with fading envelop on left and right edges
                val envelop = sin(progress * Math.PI.toFloat())
                val sine = sin(progress * 5 * Math.PI.toFloat() + waveOffset)
                val currentY = waveStartY + (sine * 35f * envelop)
                wavePath.lineTo(currentX, currentY)
            }

            drawPath(
                path = wavePath,
                color = CyberCyan,
                style = Stroke(width = 3f, cap = StrokeCap.Round)
            )
        }
    }
}

// ==========================================
// 4-B. SCHEDULE & TASKS TAB: Calendar events + Automation
// ==========================================
@Composable
fun ScheduleTabScreen(viewModel: JarvisViewModel) {
    val calendarEvents by viewModel.calendarEvents.collectAsState()
    val tasks by viewModel.scheduledTasks.collectAsState()
    val isAlarmActive by viewModel.alarmActive.collectAsState()
    val hour by viewModel.alarmHour.collectAsState()
    val minute by viewModel.alarmMinute.collectAsState()

    var showAlarmPicker by remember { mutableStateOf(false) }
    var inputHour by remember { mutableStateOf(hour.toString()) }
    var inputMinute by remember { mutableStateOf(minute.toString()) }

    var calendarPermissionGranted by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        calendarPermissionGranted = granted
        if (granted) {
            viewModel.loadCalendarEvents()
        }
    }

    LaunchedEffect(Unit) {
        permissionLauncher.launch(Manifest.permission.READ_CALENDAR)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceNavyDark)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section: Morning Alarm Configuration Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SpaceCardNavy),
                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Alarm, contentDescription = "", tint = CyberCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "AURORA MORNING ALARM",
                                color = White,
                                fontSize = 14.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Switch(
                            checked = isAlarmActive,
                            onCheckedChange = { viewModel.setMorningAlarm(hour, minute, it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = SpaceNavyDark,
                                checkedTrackColor = CyberCyan,
                                uncheckedThumbColor = MutedGray,
                                uncheckedTrackColor = SpaceCardNavy
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Alarm Clock Time: ${String.format("%02d:%02d", hour, minute)}",
                        color = CyberBlue,
                        fontSize = 18.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold
                    )

                    Text(
                        text = "Neco will initiate an interactive multi-language cyber voice briefing greeting upon trigger.",
                        color = MutedGray,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                    )

                    Button(
                        onClick = { showAlarmPicker = true },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan.copy(alpha = 0.2f), contentColor = CyberCyan),
                        border = BorderStroke(1.dp, CyberCyan),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("CONFIGURE ALARM TIME", fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }

        // Section: Today's Google Calendar Synchronization List
        item {
            Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CalendarToday, contentDescription = "", tint = CyberCyan, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "GOOGLE CALENDAR SYNC (TODAY)",
                    color = CyberBlue,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (calendarEvents.isEmpty()) {
            item {
                Text(
                    "Scanning calendars... No scheduled segments found.",
                    color = MutedGray,
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        } else {
            items(calendarEvents) { event ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SpaceCardNavy, RoundedCornerShape(10.dp))
                        .border(BorderStroke(1.dp, CyberMutedBlue.copy(alpha = 0.4f)), RoundedCornerShape(10.dp))
                        .padding(14.dp)
                ) {
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = event.title,
                                color = White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = event.formattedTime,
                                color = CyberCyan,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        if (event.location.isNotEmpty()) {
                            Text(
                                text = "Location: ${event.location}",
                                color = MutedGray,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Section: System Automation Scheduler Task List
        item {
            Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.SettingsPhone, contentDescription = "", tint = CyberOrange, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "PENDING SYSTEM AUTOMATION QUEUE",
                    color = CyberOrange,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        val pendingTasks = tasks.filter { !it.isCompleted }
        if (pendingTasks.isEmpty()) {
            item {
                Text(
                    "No pending autonomous WhatsApp, SMS or Calling routines configured.",
                    color = MutedGray,
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        } else {
            items(pendingTasks) { task ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SpaceCardNavy, RoundedCornerShape(10.dp))
                        .border(BorderStroke(1.dp, CyberOrange.copy(alpha = 0.3f)), RoundedCornerShape(10.dp))
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(
                                            when (task.taskType) {
                                                "WHATSAPP" -> Color(0xFF25D366).copy(alpha = 0.2f)
                                                "SMS" -> CyberBlue.copy(alpha = 0.2f)
                                                else -> CyberCyan.copy(alpha = 0.2f)
                                            }
                                        )
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = task.taskType,
                                        color = when (task.taskType) {
                                            "WHATSAPP" -> Color(0xFF25D366)
                                            "SMS" -> CyberBlue
                                            else -> CyberCyan
                                        },
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                                
                                Spacer(modifier = Modifier.width(8.dp))
                                
                                Text(
                                    text = "To: ${task.contactName}",
                                    color = White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            
                            if (task.message.isNotEmpty()) {
                                Text(
                                    text = "\"${task.message}\"",
                                    color = MutedGray,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            
                            val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
                            Text(
                                text = "Armed Trigger: ${sdf.format(Date(task.timeInMillis))}",
                                color = CyberOrange,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }

                        IconButton(onClick = { viewModel.deleteScheduledTask(task.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = CyberRed)
                        }
                    }
                }
            }
        }
    }

    // Custom Alarm Picker Dialog
    if (showAlarmPicker) {
        AlertDialog(
            onDismissRequest = { showAlarmPicker = false },
            title = { Text("AURORA TIME SELECTOR", color = CyberCyan, fontFamily = FontFamily.Monospace) },
            text = {
                Column {
                    Text("Select military code for waking trigger:", color = White, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = inputHour,
                            onValueChange = { inputHour = it },
                            label = { Text("Hour (0-23)", color = CyberBlue) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = White, unfocusedTextColor = White),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = inputMinute,
                            onValueChange = { inputMinute = it },
                            label = { Text("Min (0-59)", color = CyberBlue) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = White, unfocusedTextColor = White),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val h = inputHour.toIntOrNull() ?: 7
                        val m = inputMinute.toIntOrNull() ?: 0
                        viewModel.setMorningAlarm(h.coerceIn(0, 23), m.coerceIn(0, 59), true)
                        showAlarmPicker = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = SpaceNavyDark)
                ) {
                    Text("COMMIT TIME", fontFamily = FontFamily.Monospace)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAlarmPicker = false }) {
                    Text("CANCEL", color = MutedGray)
                }
            },
            containerColor = SpaceCardNavy
        )
    }
}

// ==========================================
// 4-C. MEMORIES TAB: Review items saved inside database
// ==========================================
@Composable
fun MemoriesTabScreen(viewModel: JarvisViewModel) {
    val memories by viewModel.memoryNotes.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceNavyDark)
            .padding(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Memory, contentDescription = "", tint = CyberCyan)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                "Neco SYSTEM ARCHIVES",
                color = White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }
        
        Text(
            "Every verbal memo Neco remembers is cached inside your device's core Room Database.",
            color = MutedGray,
            fontSize = 12.sp,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (memories.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.FolderOpen, contentDescription = "", tint = CyberMutedBlue, modifier = Modifier.size(60.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "ARCHIVE EMPTY",
                        color = CyberBlue,
                        fontSize = 14.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Say 'Remember my locker key is in the drawer' to add.",
                        color = MutedGray,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(memories) { memo ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SpaceCardNavy, RoundedCornerShape(10.dp))
                            .border(BorderStroke(1.dp, CyberCyan.copy(alpha = 0.2f)), RoundedCornerShape(10.dp))
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "KEY SUBJECT: ${memo.keyKeyword.uppercase(Locale.getDefault())}",
                                    color = CyberCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = memo.parsedInformation,
                                    color = White,
                                    fontSize = 14.sp,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                                
                                val date = Date(memo.timestamp)
                                val format = SimpleDateFormat("MMM d, yyyy - hh:mm a", Locale.getDefault())
                                Text(
                                    text = "Synthesized: ${format.format(date)}",
                                    color = MutedGray,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }

                            IconButton(onClick = { viewModel.deleteMemory(memo.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete memo", tint = CyberRed)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 4-D. PERSONALIZATION & SETTINGS CONFIG TAB
// ==========================================
@Composable
fun ConfigTabScreen(viewModel: JarvisViewModel) {
    val userName by viewModel.userName.collectAsState()
    val nickname by viewModel.assistantNickname.collectAsState()
    val lang by viewModel.language.collectAsState()
    val rate by viewModel.speechRate.collectAsState()
    val pitch by viewModel.speechPitch.collectAsState()

    val formName by viewModel.formName.collectAsState()
    val formAge by viewModel.formAge.collectAsState()
    val formOccupation by viewModel.formOccupation.collectAsState()
    val formCountry by viewModel.formCountry.collectAsState()
    val formScreenTime by viewModel.formScreenTime.collectAsState()

    var showProfileEditor by remember { mutableStateOf(false) }

    var editedName by remember { mutableStateOf(userName) }
    var editedAge by remember { mutableStateOf(formAge) }
    var editedJob by remember { mutableStateOf(formOccupation) }
    var editedCountry by remember { mutableStateOf(formCountry) }
    var editedScreenTime by remember { mutableStateOf(formScreenTime) }

    var nickNameInput by remember { mutableStateOf(nickname) }
    var langSelect by remember { mutableStateOf(lang) }
    var rateSelect by remember { mutableStateOf(rate) }
    var pitchSelect by remember { mutableStateOf(pitch) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceNavyDark)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Bio-Signature Profile Status Overview
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SpaceCardNavy),
                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "MASTER PROFILE MATRIX",
                            color = CyberCyan,
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = {
                            editedName = userName
                            editedAge = formAge
                            editedJob = formOccupation
                            editedCountry = formCountry
                            editedScreenTime = formScreenTime
                            showProfileEditor = true
                        }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Profile", tint = CyberBlue)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = userName,
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column {
                            Text("Age Matrix", color = MutedGray, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            Text(formAge, color = White, fontSize = 14.sp)
                        }
                        Column {
                            Text("Occupation Sector", color = MutedGray, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            Text(formOccupation, color = White, fontSize = 14.sp)
                        }
                        Column {
                            Text("Geo Sector", color = MutedGray, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            Text(formCountry, color = White, fontSize = 14.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Daily Screen metric: ${"%.1f".format(formScreenTime)} hours/day", color = CyberBlue, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }

        // Section: Personalization Settings Form
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SpaceCardNavy),
                border = BorderStroke(1.dp, CyberMutedBlue.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "SYNTHETIC CORE CONFIG",
                        color = CyberBlue,
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    // 1. Assistant Name Entry
                    OutlinedTextField(
                        value = nickNameInput,
                        onValueChange = { nickNameInput = it },
                        label = { Text("Assistant Designator (e.g. Neco, FRIDAY)", color = CyberCyan) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = White, unfocusedTextColor = White,
                            focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberMutedBlue
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // 2. Language selection row EN SI TA
                    Text(
                        "AI MATRIX LANGUAGE CODE",
                        color = MutedGray,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf("EN" to "English", "SI" to "Sinhala", "TA" to "Tamil").forEach { (code, label) ->
                            val selected = langSelect == code
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) CyberCyan else SpaceNavyDark)
                                    .border(BorderStroke(1.dp, if (selected) CyberCyan else CyberMutedBlue), RoundedCornerShape(8.dp))
                                    .clickable { langSelect = code }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) SpaceNavyDark else White,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 3. Speech Rate (Slider)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("SPEECH FREQUENCY ENGINE", color = MutedGray, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        Text("${"%.2f".format(rateSelect)}x", color = CyberCyan, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    }
                    Slider(
                        value = rateSelect,
                        onValueChange = { rateSelect = it },
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(thumbColor = CyberCyan, activeTrackColor = CyberCyan)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // 4. Speech Pitch (Slider)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("VOCAL WAVE PITCH RESONATOR", color = MutedGray, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        Text("${"%.2f".format(pitchSelect)}x", color = CyberBlue, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    }
                    Slider(
                        value = pitchSelect,
                        onValueChange = { pitchSelect = it },
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(thumbColor = CyberBlue, activeTrackColor = CyberBlue)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            viewModel.updateSettings(nickNameInput, langSelect, rateSelect, pitchSelect)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = SpaceNavyDark),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("APPLY COGNITIVE HARDWARE", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Section: About Us & Branding Page
        item {
            val context = LocalContext.current
            Card(
                colors = CardDefaults.cardColors(containerColor = SpaceCardNavy),
                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "SYSTEM INFORMATION / ABOUT",
                        color = CyberCyan,
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 14.dp)
                    )

                    // App Header Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Futuristic visual box
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(CyberCyan.copy(alpha = 0.1f))
                                .border(BorderStroke(1.dp, CyberCyan), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "NC",
                                color = CyberCyan,
                                fontSize = 18.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column {
                            Text(
                                "NeCo App",
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                "Version: Neco0.1",
                                color = CyberBlue,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Developer Information Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "DEVELOPED BY:",
                            color = MutedGray,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            "DemonLabs",
                            color = CyberAccentText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 14.dp),
                        color = CyberMutedBlue.copy(alpha = 0.3f)
                    )

                    Text(
                        "CONNECT WITH US",
                        color = MutedGray,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )

                    // Email Interactive Button
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SpaceNavyDark),
                        border = BorderStroke(1.dp, CyberBlue.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:demonLabs0101@gamil.com")
                                    putExtra(Intent.EXTRA_SUBJECT, "Inquiry about NeCo")
                                }
                                try {
                                    context.startActivity(Intent.createChooser(emailIntent, "Send Email"))
                                } catch (e: Exception) {
                                    Toast.makeText(context, "No email applications found.", Toast.LENGTH_SHORT).show()
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Email,
                                contentDescription = "EmailIcon",
                                tint = CyberBlue,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    "EMAIL INQUIRY",
                                    color = MutedGray,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    "demonLabs0101@gamil.com",
                                    color = White,
                                    fontSize = 13.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // WhatsApp Interactive Button
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SpaceNavyDark),
                        border = BorderStroke(1.dp, CyberGreen.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val whatsAppUrl = "https://api.whatsapp.com/send?phone=94729839101"
                                val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse(whatsAppUrl))
                                try {
                                    context.startActivity(waIntent)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Could not open WhatsApp. Launching Dialer...", Toast.LENGTH_SHORT).show()
                                    try {
                                        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:0729839101"))
                                        context.startActivity(dialIntent)
                                    } catch (ex: Exception) {
                                        Toast.makeText(context, "Unable to launch dialer.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Phone,
                                contentDescription = "WhatsAppIcon",
                                tint = CyberGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    "WHATSAPP / CALL",
                                    color = MutedGray,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    "0729839101",
                                    color = White,
                                    fontSize = 13.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Modern Profile Editor Dialog
    if (showProfileEditor) {
        AlertDialog(
            onDismissRequest = { showProfileEditor = false },
            title = { Text("EDIT MASTER IDENTITY", color = CyberCyan, fontFamily = FontFamily.Monospace) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        OutlinedTextField(
                            value = editedName,
                            onValueChange = { editedName = it },
                            label = { Text("Full Name", color = CyberCyan) },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = White, unfocusedTextColor = White)
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = editedAge,
                            onValueChange = { editedAge = it },
                            label = { Text("Age Index", color = CyberCyan) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = White, unfocusedTextColor = White)
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = editedJob,
                            onValueChange = { editedJob = it },
                            label = { Text("Occupation Sector", color = CyberCyan) },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = White, unfocusedTextColor = White)
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = editedCountry,
                            onValueChange = { editedCountry = it },
                            label = { Text("Geo Residence Location", color = CyberCyan) },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = White, unfocusedTextColor = White)
                        )
                    }
                    item {
                        Text("DAILY SCREEN METRIC: ${"%.1f".format(editedScreenTime)} H", color = CyberCyan, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        Slider(
                            value = editedScreenTime,
                            onValueChange = { editedScreenTime = it },
                            valueRange = 0f..24f,
                            steps = 24,
                            colors = SliderDefaults.colors(thumbColor = CyberCyan, activeTrackColor = CyberCyan)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateProfile(editedName, editedAge, editedJob, editedCountry, editedScreenTime)
                        showProfileEditor = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = SpaceNavyDark)
                ) {
                    Text("ALIGN BIOMETRICS", fontFamily = FontFamily.Monospace)
                }
            },
            dismissButton = {
                TextButton(onClick = { showProfileEditor = false }) {
                    Text("CANCEL", color = MutedGray)
                }
            },
            containerColor = SpaceCardNavy
        )
    }
}
