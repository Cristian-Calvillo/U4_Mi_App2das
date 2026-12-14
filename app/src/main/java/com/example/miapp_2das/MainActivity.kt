package com.example.miapp_2das

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.miapp_2das.ui.theme.MiApp_2dasTheme
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.database
import com.google.firebase.firestore.firestore
import com.google.firebase.initialize

private val PurplePrimary = Color(0xFF6A1B9A)
private val PurpleLightBg = Color(0xFFEDE7F6)
private val ScreenBg = Color(0xFFF6F2FA)
private val GreenBg = Color(0xFFE8F5E9)
private val GreenText = Color(0xFF2E7D32)
private val RedBorder = Color(0xFFD32F2F)
private val RedLightBg = Color(0xFFFFEBEE)

data class Contact(
    val id: String = "",
    val userId: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val phone: String = "",
    val email: String = "",
    val company: String = "",
    val state: String = "",
    val city: String = "",
    val address: String = "",
    val zip: String = ""
) {
    fun initials(): String {
        val f = firstName.trim().firstOrNull()?.uppercaseChar() ?: '?'
        val l = lastName.trim().firstOrNull()?.uppercaseChar() ?: ' '
        return "$f$l".trim()
    }

    fun fullName(): String = "$firstName $lastName".trim()
}

private enum class AppScreen { LIST, ADD, EDIT }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Inicialización de Firebase + App Check (Play Integrity)
        Firebase.initialize(context = this)
        Firebase.appCheck.installAppCheckProviderFactory(
            PlayIntegrityAppCheckProviderFactory.getInstance()
        )

        enableEdgeToEdge()
        setContent {
            MiApp_2dasTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = ScreenBg) {
                    ContactsAppRoot()
                }
            }
        }
    }
}

@Composable
fun ContactsAppRoot() {
    val auth = remember { FirebaseAuth.getInstance() }
    var currentUser by remember { mutableStateOf(auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(auth = auth)
    } else {
        ContactsMainFlow(
            userId = currentUser!!.uid,
            userEmail = currentUser!!.email ?: "",
            onSignOut = { auth.signOut() }
        )
    }
}

@Composable
fun AuthScreen(auth: FirebaseAuth) {
    val context = LocalContext.current
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(PurpleLightBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Person, contentDescription = null, tint = PurplePrimary, modifier = Modifier.size(44.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text("Contacts (Firebase)", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = PurplePrimary)
        Text("Inicia sesión o regístrate para continuar", fontSize = 14.sp, color = Color.Gray)
        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Correo electrónico") },
            leadingIcon = { Icon(Icons.Default.Email, null, tint = PurplePrimary) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Contraseña (mín. 6 caracteres)") },
            leadingIcon = { Icon(Icons.Default.Lock, null, tint = PurplePrimary) },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(20.dp))

        if (isLoading) {
            CircularProgressIndicator(color = PurplePrimary)
        } else {
            Button(
                onClick = {
                    if (email.isBlank() || password.length < 6) {
                        Toast.makeText(context, "Ingresa correo y contraseña (mín. 6 caracteres)", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    isLoading = true
                    auth.signInWithEmailAndPassword(email.trim(), password.trim())
                        .addOnSuccessListener { isLoading = false }
                        .addOnFailureListener {
                            isLoading = false
                            Toast.makeText(context, "Error: ${it.message}", Toast.LENGTH_LONG).show()
                        }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Iniciar Sesión")
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    if (email.isBlank() || password.length < 6) {
                        Toast.makeText(context, "Ingresa correo y contraseña (mín. 6 caracteres)", Toast.LENGTH_SHORT).show()
                        return@OutlinedButton
                    }
                    isLoading = true
                    auth.createUserWithEmailAndPassword(email.trim(), password.trim())
                        .addOnSuccessListener {
                            isLoading = false
                            Toast.makeText(context, "Cuenta creada correctamente", Toast.LENGTH_SHORT).show()
                        }
                        .addOnFailureListener {
                            isLoading = false
                            Toast.makeText(context, "Error al registrar: ${it.message}", Toast.LENGTH_LONG).show()
                        }
                },
                border = BorderStroke(1.dp, PurplePrimary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Crear cuenta nueva", color = PurplePrimary)
            }
        }
    }
}

@Composable
fun ContactsMainFlow(
    userId: String,
    userEmail: String,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val firestore = remember { Firebase.firestore }
    val realtimeRef = remember { Firebase.database.reference.child("usuarios").child(userId).child("registrosActivos") }

    var currentScreen by remember { mutableStateOf(AppScreen.LIST) }
    var selectedContact by remember { mutableStateOf<Contact?>(null) }
    val contacts = remember { mutableStateListOf<Contact>() }
    var realtimeCount by remember { mutableIntStateOf(0) }

    // Escuchar contactos en Cloud Firestore (vinculados al usuario autenticado)
    DisposableEffect(userId) {
        val reg = firestore.collection("contacts")
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Toast.makeText(context, "Firestore error: ${error.message}", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }
                contacts.clear()
                snapshot?.documents?.forEach { doc ->
                    val c = doc.toObject(Contact::class.java)?.copy(id = doc.id)
                    if (c != null) contacts.add(c)
                }
                // Sincronizar conteo en vivo con Realtime Database
                realtimeRef.setValue(contacts.size)
            }
        onDispose { reg.remove() }
    }

    // Escuchar conteo en vivo desde Realtime Database
    DisposableEffect(userId) {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                realtimeCount = snapshot.getValue(Int::class.java) ?: contacts.size
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        realtimeRef.addValueEventListener(listener)
        onDispose { realtimeRef.removeEventListener(listener) }
    }

    when (currentScreen) {
        AppScreen.LIST -> ContactsListScreen(
            contacts = contacts,
            realtimeCount = realtimeCount,
            userEmail = userEmail,
            onSignOut = onSignOut,
            onAddClick = {
                selectedContact = null
                currentScreen = AppScreen.ADD
            },
            onContactClick = { contact ->
                selectedContact = contact
                currentScreen = AppScreen.EDIT
            }
        )

        AppScreen.ADD -> ContactFormScreen(
            title = "Add new contact",
            initialContact = null,
            onBack = { currentScreen = AppScreen.LIST },
            onSave = { newContact ->
                val docRef = firestore.collection("contacts").document()
                val toSave = newContact.copy(id = docRef.id, userId = userId)
                docRef.set(toSave)
                    .addOnSuccessListener {
                        Toast.makeText(context, "Contacto guardado en Firestore", Toast.LENGTH_SHORT).show()
                        currentScreen = AppScreen.LIST
                    }
                    .addOnFailureListener {
                        Toast.makeText(context, "Error: ${it.message}", Toast.LENGTH_LONG).show()
                    }
            },
            onDelete = null
        )

        AppScreen.EDIT -> {
            val contact = selectedContact
            if (contact != null) {
                ContactFormScreen(
                    title = "Edit contact",
                    initialContact = contact,
                    onBack = { currentScreen = AppScreen.LIST },
                    onSave = { updated ->
                        firestore.collection("contacts").document(contact.id)
                            .set(updated.copy(id = contact.id, userId = userId))
                            .addOnSuccessListener {
                                Toast.makeText(context, "Contacto actualizado", Toast.LENGTH_SHORT).show()
                                currentScreen = AppScreen.LIST
                            }
                            .addOnFailureListener {
                                Toast.makeText(context, "Error: ${it.message}", Toast.LENGTH_LONG).show()
                            }
                    },
                    onDelete = {
                        firestore.collection("contacts").document(contact.id)
                            .delete()
                            .addOnSuccessListener {
                                Toast.makeText(context, "Contacto eliminado", Toast.LENGTH_SHORT).show()
                                currentScreen = AppScreen.LIST
                            }
                            .addOnFailureListener {
                                Toast.makeText(context, "Error: ${it.message}", Toast.LENGTH_LONG).show()
                            }
                    }
                )
            } else {
                currentScreen = AppScreen.LIST
            }
        }
    }
}

@Composable
fun ContactsListScreen(
    contacts: List<Contact>,
    realtimeCount: Int,
    userEmail: String,
    onSignOut: () -> Unit,
    onAddClick: () -> Unit,
    onContactClick: (Contact) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var showLogoutDialog by remember { mutableStateOf(false) }

    val filtered = remember(contacts.size, searchQuery) {
        if (searchQuery.isBlank()) contacts
        else contacts.filter {
            it.fullName().contains(searchQuery, ignoreCase = true) ||
                    it.company.contains(searchQuery, ignoreCase = true)
        }
    }

    Scaffold(
        containerColor = ScreenBg,
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        throw RuntimeException("Test Crash (Unidad 4 Firebase)")
                    },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = RedLightBg,
                        contentColor = RedBorder
                    ),
                    border = BorderStroke(1.dp, RedBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("! Test Crashlytics", fontWeight = FontWeight.Medium)
                }

                FloatingActionButton(
                    onClick = onAddClick,
                    containerColor = PurplePrimary,
                    contentColor = Color.White,
                    shape = CircleShape
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Agregar contacto")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.width(64.dp))
                Text(
                    "Contacts (Firestore)",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF1F1F1F)
                )
                Surface(
                    onClick = { showLogoutDialog = true },
                    shape = RoundedCornerShape(20.dp),
                    color = PurpleLightBg,
                    border = BorderStroke(1.dp, PurplePrimary)
                ) {
                    Text(
                        "Auth OK",
                        color = PurplePrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Buscar por nombre o empresa...", fontSize = 14.sp) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = PurplePrimary) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = GreenBg,
                border = BorderStroke(1.dp, GreenText),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "● Realtime DB: $realtimeCount registros activos en vivo",
                    color = GreenText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            Spacer(Modifier.height(12.dp))

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No hay contactos aún. Presiona + para agregar.", color = Color.Gray)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(filtered, key = { it.id }) { contact ->
                        Card(
                            onClick = { onContactClick(contact) },
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = PurpleLightBg,
                                    border = BorderStroke(1.5.dp, PurplePrimary),
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            contact.initials(),
                                            color = PurplePrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp
                                        )
                                    }
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(contact.fullName(), fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                                    if (contact.company.isNotBlank()) {
                                        Text(contact.company, color = PurplePrimary, fontSize = 13.sp)
                                    }
                                    if (contact.phone.isNotBlank()) {
                                        Text(contact.phone, color = Color.Gray, fontSize = 13.sp)
                                    }
                                }
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = PurplePrimary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Sesión activa") },
            text = { Text("Conectado como:\n$userEmail\n\n¿Deseas cerrar sesión?") },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedBorder)
                ) { Text("Cerrar sesión") }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactFormScreen(
    title: String,
    initialContact: Contact?,
    onBack: () -> Unit,
    onSave: (Contact) -> Unit,
    onDelete: (() -> Unit)?
) {
    val context = LocalContext.current
    var firstName by remember { mutableStateOf(initialContact?.firstName ?: "") }
    var lastName by remember { mutableStateOf(initialContact?.lastName ?: "") }
    var phone by remember { mutableStateOf(initialContact?.phone ?: "") }
    var email by remember { mutableStateOf(initialContact?.email ?: "") }
    var company by remember { mutableStateOf(initialContact?.company ?: "") }
    var state by remember { mutableStateOf(initialContact?.state ?: "") }
    var city by remember { mutableStateOf(initialContact?.city ?: "") }
    var address by remember { mutableStateOf(initialContact?.address ?: "") }
    var zip by remember { mutableStateOf(initialContact?.zip ?: "") }
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = ScreenBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ScreenBg),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = PurplePrimary)
                    }
                },
                title = { Text(title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold) },
                actions = {
                    IconButton(onClick = {
                        if (firstName.isBlank()) {
                            Toast.makeText(context, "El nombre es obligatorio", Toast.LENGTH_SHORT).show()
                        } else {
                            onSave(
                                Contact(
                                    firstName = firstName.trim(),
                                    lastName = lastName.trim(),
                                    phone = phone.trim(),
                                    email = email.trim(),
                                    company = company.trim(),
                                    state = state.trim(),
                                    city = city.trim(),
                                    address = address.trim(),
                                    zip = zip.trim()
                                )
                            )
                        }
                    }) {
                        Icon(Icons.Default.Check, contentDescription = "Guardar", tint = PurplePrimary)
                    }
                    if (onDelete != null) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = PurplePrimary)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = PurpleLightBg,
                border = BorderStroke(2.dp, PurplePrimary),
                modifier = Modifier.size(84.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (initialContact != null) {
                        Text(
                            initialContact.initials(),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = PurplePrimary
                        )
                    } else {
                        Icon(Icons.Default.Person, null, tint = Color.Gray, modifier = Modifier.size(48.dp))
                    }
                }
            }
            if (initialContact != null) {
                Spacer(Modifier.height(8.dp))
                Text(initialContact.fullName(), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(16.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ContactFieldRow(Icons.Default.Person, "First Name (Nombre)", firstName) { firstName = it }
                    ContactFieldRow(Icons.Default.Badge, "Last Name (Apellido)", lastName) { lastName = it }
                    ContactFieldRow(Icons.Default.Phone, "Phone (Teléfono)", phone) { phone = it }
                    ContactFieldRow(Icons.Default.Email, "Email (Correo)", email) { email = it }
                    ContactFieldRow(Icons.Default.Business, "Company (Empresa)", company) { company = it }
                    ContactFieldRow(Icons.Default.Map, "State (Estado)", state) { state = it }
                    ContactFieldRow(Icons.Default.LocationCity, "City (Ciudad)", city) { city = it }
                    ContactFieldRow(Icons.Default.Home, "Address (Dirección)", address) { address = it }
                    ContactFieldRow(Icons.Default.MarkunreadMailbox, "Zip (Código Postal)", zip) { zip = it }
                }
            }
        }
    }

    if (showDeleteDialog && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            icon = {
                Surface(
                    shape = CircleShape,
                    color = RedLightBg,
                    border = BorderStroke(1.5.dp, RedBorder),
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("!", color = RedBorder, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    }
                }
            },
            title = {
                Text("Eliminar registro", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "¿Deseas eliminar a ${initialContact?.fullName()} de Cloud Firestore?",
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Esta acción actualizará Realtime DB.",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedBorder),
                    shape = RoundedCornerShape(10.dp)
                ) { Text("Eliminar") }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDeleteDialog = false },
                    shape = RoundedCornerShape(10.dp)
                ) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun ContactFieldRow(
    icon: ImageVector,
    label: String,
    value: String,
    onValueChange: (String) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Icon(icon, contentDescription = label, tint = PurplePrimary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label, fontSize = 13.sp) },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f)
        )
    }
}