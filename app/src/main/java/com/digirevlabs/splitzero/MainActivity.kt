package com.digirevlabs.splitzero

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

private val BgObsidian = Color(0xFF0B0E14)
private val SurfaceCard = Color(0xFF141923)
private val SurfaceElevated = Color(0xFF1B2230)
private val BorderSubtle = Color(0x18FFFFFF)
private val TextPrimary = Color(0xFFF2F5FA)
private val TextMuted = Color(0xFF919EB4)
private val MintEmerald = Color(0xFF10B981)
private val ElectricCyan = Color(0xFF00E5FF)
private val WarmAmber = Color(0xFFF59E0B)
private val SoftRose = Color(0xFFF87171)

private val Currencies = listOf("$", "€", "£", "₹", "¥", "CA$", "A$")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = MintEmerald,
                    secondary = ElectricCyan,
                    background = BgObsidian,
                    surface = SurfaceCard,
                    onPrimary = Color.Black,
                    onBackground = TextPrimary,
                    onSurface = TextPrimary
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = BgObsidian) {
                    SplitZeroApp()
                }
            }
        }
    }
}

@Composable
fun SplitZeroApp(vm: SplitZeroViewModel = viewModel()) {
    val groups by vm.groups.collectAsState()
    var selectedGroupId by remember { mutableStateOf<String?>(null) }
    var showNewGroupDialog by remember { mutableStateOf(false) }

    val selectedGroup = groups.firstOrNull { it.id == selectedGroupId }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(MintEmerald.copy(alpha = 0.13f), BgObsidian),
                    center = Offset(540f, 120f),
                    radius = 900f
                )
            )
    ) {
        if (selectedGroup != null) {
            GroupDetailScreen(
                group = selectedGroup,
                onBack = { selectedGroupId = null },
                onDeleteGroup = {
                    vm.deleteGroup(selectedGroup.id)
                    selectedGroupId = null
                },
                onAddExpense = { title, cents, payerId, participants, mode, shares, exact, category ->
                    vm.addExpense(
                        groupId = selectedGroup.id,
                        title = title,
                        amountCents = cents,
                        paidByMemberId = payerId,
                        participantIds = participants,
                        splitMode = mode,
                        sharesByMember = shares,
                        exactCentsByMember = exact,
                        category = category
                    )
                },
                onDeleteExpense = { expenseId -> vm.deleteExpense(selectedGroup.id, expenseId) },
                onMarkSettled = { transfer -> vm.markTransferSettled(selectedGroup.id, transfer) }
            )
        } else {
            GroupsDashboardScreen(
                groups = groups,
                onSelectGroup = { selectedGroupId = it.id },
                onCreateNew = { showNewGroupDialog = true },
                onSeedDemo = { vm.seedDemoTrip() }
            )
        }

        if (showNewGroupDialog) {
            NewGroupDialog(
                onDismiss = { showNewGroupDialog = false },
                onCreate = { name, currency, members ->
                    vm.createGroup(name, currency, members)
                    showNewGroupDialog = false
                }
            )
        }
    }
}

@Composable
private fun GroupsDashboardScreen(
    groups: List<ExpenseGroup>,
    onSelectGroup: (ExpenseGroup) -> Unit,
    onCreateNew: () -> Unit,
    onSeedDemo: () -> Unit
) {
    val uriHandler = LocalUriHandler.current

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateNew,
                containerColor = MintEmerald,
                contentColor = Color.Black,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("New Group", fontWeight = FontWeight.Bold) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // Brand header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.clickable { uriHandler.openUri("https://digirevlabs.com") }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MintEmerald)
                        )
                        Text(
                            text = "SPLITZERO",
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 2.sp
                        )
                    }
                    Text(
                        text = "by DigiRevLabs • 100% Offline • Zero Limits",
                        color = MintEmerald,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(SurfaceCard)
                        .border(1.dp, BorderSubtle, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "${groups.size} ${if (groups.size == 1) "GROUP" else "GROUPS"}",
                        color = TextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            if (groups.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(SurfaceCard)
                        .border(1.dp, BorderSubtle, RoundedCornerShape(20.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MintEmerald.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = MintEmerald, modifier = Modifier.size(28.dp))
                    }
                    Text(
                        text = "Split trips & dinners with zero accounts",
                        color = TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "No daily expense caps, no cloud logins, and zero ads. Add expenses offline and share a clean WhatsApp settlement summary in one tap.",
                        color = TextMuted,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 6.dp)) {
                        Button(
                            onClick = onCreateNew,
                            colors = ButtonDefaults.buttonColors(containerColor = MintEmerald, contentColor = Color.Black)
                        ) {
                            Text("Create Group", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = onSeedDemo) {
                            Text("Try Demo Trip", color = ElectricCyan)
                        }
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(groups, key = { it.id }) { group ->
                        GroupCard(group = group, onClick = { onSelectGroup(group) })
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupCard(group: ExpenseGroup, onClick: () -> Unit) {
    val total = SettlementEngine.totalSpendCents(group)
    val transfers = SettlementEngine.simplifyDebts(group)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceCard)
            .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = group.name,
                color = TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = SettlementEngine.formatMoney(total, group.currencySymbol),
                color = MintEmerald,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                group.members.take(4).forEach { m ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(SurfaceElevated)
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(m.name, color = TextMuted, fontSize = 11.sp)
                    }
                }
                if (group.members.size > 4) {
                    Text("+${group.members.size - 4}", color = TextMuted, fontSize = 11.sp)
                }
            }

            val badgeColor = if (transfers.isEmpty()) MintEmerald else WarmAmber
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(badgeColor.copy(alpha = 0.14f))
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    text = if (transfers.isEmpty()) "SETTLED" else "${transfers.size} TO SETTLE",
                    color = badgeColor,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
private fun GroupDetailScreen(
    group: ExpenseGroup,
    onBack: () -> Unit,
    onDeleteGroup: () -> Unit,
    onAddExpense: (String, Long, String, List<String>, SplitMode, Map<String, Int>, Map<String, Long>, ExpenseCategory) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onMarkSettled: (SettlementTransfer) -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) }
    var showAddExpense by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val balances = remember(group) { SettlementEngine.calculateBalances(group) }
    val transfers = remember(group) { SettlementEngine.simplifyDebts(group) }
    val totalSpend = remember(group) { SettlementEngine.totalSpendCents(group) }
    val memberById = remember(group.members) { group.members.associateBy { it.id } }

    fun shareSummary() {
        val text = SettlementEngine.buildShareSummary(group)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${group.name} — SplitZero Summary")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share Trip Summary"))
    }

    fun copySummary() {
        val text = SettlementEngine.buildShareSummary(group)
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("SplitZero Summary", text))
        Toast.makeText(context, "Copied WhatsApp summary!", Toast.LENGTH_SHORT).show()
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddExpense = true },
                containerColor = MintEmerald,
                contentColor = Color.Black,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Add Expense", fontWeight = FontWeight.Bold) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            // Top Nav Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Column {
                        Text(
                            text = group.name,
                            color = TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Total ${SettlementEngine.formatMoney(totalSpend, group.currencySymbol)} • ${group.members.size} members",
                            color = TextMuted,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
                Row {
                    IconButton(onClick = { shareSummary() }) {
                        Icon(Icons.Default.Share, contentDescription = "Share Summary", tint = MintEmerald)
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Group", tint = SoftRose)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // 3-tab segmented control
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceCard)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Expenses (${group.expenses.size})", "Balances", "Settle (${transfers.size})").forEachIndexed { idx, label ->
                    val selected = activeTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) MintEmerald else Color.Transparent)
                            .clickable { activeTab = idx }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) Color.Black else TextMuted,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            when (activeTab) {
                0 -> {
                    if (group.expenses.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(SurfaceCard)
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No expenses yet. Tap + Add Expense to start splitting.", color = TextMuted, fontSize = 13.sp)
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 86.dp)
                        ) {
                            items(group.expenses, key = { it.id }) { exp ->
                                val payer = memberById[exp.paidByMemberId]?.name ?: "Unknown"
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(SurfaceCard)
                                        .border(1.dp, BorderSubtle, RoundedCornerShape(13.dp))
                                        .padding(13.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(exp.title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                            if (exp.category == ExpenseCategory.SETTLEMENT) {
                                                Text(
                                                    "PAID",
                                                    color = MintEmerald,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = FontFamily.Monospace
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Paid by $payer • ${exp.splitMode.label} (${exp.participantIds.size} people)",
                                            color = TextMuted,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Text(
                                        text = SettlementEngine.formatMoney(exp.amountCents, group.currencySymbol),
                                        color = if (exp.category == ExpenseCategory.SETTLEMENT) ElectricCyan else TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    IconButton(onClick = { onDeleteExpense(exp.id) }) {
                                        Icon(Icons.Default.Close, contentDescription = "Remove", tint = TextMuted, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 86.dp)
                    ) {
                        items(balances, key = { it.member.id }) { bal ->
                            val accent = when {
                                bal.netCents > 0L -> MintEmerald
                                bal.netCents < 0L -> WarmAmber
                                else -> TextMuted
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(SurfaceCard)
                                    .border(1.dp, BorderSubtle, RoundedCornerShape(13.dp))
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(bal.member.name, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "Paid ${SettlementEngine.formatMoney(bal.paidCents, group.currencySymbol)} • Share ${SettlementEngine.formatMoney(bal.owedCents, group.currencySymbol)}",
                                        color = TextMuted,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = (if (bal.netCents > 0) "+" else "") + SettlementEngine.formatMoney(bal.netCents, group.currencySymbol),
                                        color = accent,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = if (bal.netCents > 0) "gets back" else if (bal.netCents < 0) "owes" else "settled",
                                        color = accent.copy(alpha = 0.85f),
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }
                }

                2 -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 86.dp)
                    ) {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = { shareSummary() },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = MintEmerald, contentColor = Color.Black)
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Share to WhatsApp", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = { copySummary() },
                                    modifier = Modifier.weight(0.85f)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp), tint = ElectricCyan)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy Text", color = ElectricCyan, fontSize = 12.sp)
                                }
                            }
                        }

                        if (transfers.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MintEmerald.copy(alpha = 0.12f))
                                        .border(1.dp, MintEmerald.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                        .padding(20.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Everyone is settled up!", color = MintEmerald, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            items(transfers) { t ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(SurfaceCard)
                                        .border(1.dp, WarmAmber.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${t.from.name} → ${t.to.name}",
                                            color = TextPrimary,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = SettlementEngine.formatMoney(t.amountCents, group.currencySymbol),
                                            color = WarmAmber,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                    Button(
                                        onClick = { onMarkSettled(t) },
                                        colors = ButtonDefaults.buttonColors(containerColor = SurfaceElevated, contentColor = MintEmerald)
                                    ) {
                                        Text("Mark Paid", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddExpense) {
        AddExpenseDialog(
            group = group,
            onDismiss = { showAddExpense = false },
            onSave = { title, cents, payerId, participants, mode, shares, exact, category ->
                onAddExpense(title, cents, payerId, participants, mode, shares, exact, category)
                showAddExpense = false
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = SurfaceCard,
            title = { Text("Delete ${group.name}?", color = TextPrimary) },
            text = { Text("All local expenses in this group will be permanently removed.", color = TextMuted) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteGroup()
                }) { Text("Delete", color = SoftRose, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel", color = TextMuted) }
            }
        )
    }
}

@Composable
private fun NewGroupDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, List<String>) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("$") }
    var membersRaw by remember { mutableStateOf("Alex, Sam, Priya") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        title = { Text("New Expense Group", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Group Name (e.g. Tokyo Trip)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = membersRaw,
                    onValueChange = { membersRaw = it },
                    label = { Text("Members (comma-separated)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Currency", color = TextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Currencies.forEach { sym ->
                        val selected = currency == sym
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) MintEmerald else SurfaceElevated)
                                .clickable { currency = sym }
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Text(sym, color = if (selected) Color.Black else TextPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val names = membersRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    if (name.isNotBlank() && names.size >= 2) {
                        onCreate(name, currency, names)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MintEmerald, contentColor = Color.Black)
            ) { Text("Create", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextMuted) }
        }
    )
}

@Composable
private fun AddExpenseDialog(
    group: ExpenseGroup,
    onDismiss: () -> Unit,
    onSave: (String, Long, String, List<String>, SplitMode, Map<String, Int>, Map<String, Long>, ExpenseCategory) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var paidById by remember { mutableStateOf(group.members.first().id) }
    var splitMode by remember { mutableStateOf(SplitMode.EQUAL) }
    var category by remember { mutableStateOf(ExpenseCategory.FOOD) }
    var selectedIds by remember { mutableStateOf(group.members.map { it.id }.toSet()) }
    var sharesMap by remember { mutableStateOf(group.members.associate { it.id to 1 }) }

    val parsedCents = SettlementEngine.parseCurrencyToCents(amountText) ?: 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        title = { Text("Add Expense", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Description (e.g. Ramen Dinner)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount (${group.currencySymbol})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("PAID BY", color = TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    group.members.forEach { m ->
                        val selected = paidById == m.id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) ElectricCyan else SurfaceElevated)
                                .clickable { paidById = m.id }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(m.name, color = if (selected) Color.Black else TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Text("SPLIT MODE", color = TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(SplitMode.EQUAL, SplitMode.SHARES).forEach { mode ->
                        val selected = splitMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) MintEmerald else SurfaceElevated)
                                .clickable { splitMode = mode }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(mode.label, color = if (selected) Color.Black else TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Text("SPLIT BETWEEN", color = TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                group.members.forEach { m ->
                    val included = selectedIds.contains(m.id)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(SurfaceElevated)
                            .clickable {
                                selectedIds = if (included && selectedIds.size > 1) selectedIds - m.id else selectedIds + m.id
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                imageVector = if (included) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (included) MintEmerald else TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(m.name, color = TextPrimary, fontSize = 13.sp)
                        }
                        if (included && splitMode == SplitMode.SHARES) {
                            val currentShare = sharesMap[m.id] ?: 1
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    "−",
                                    color = TextMuted,
                                    modifier = Modifier
                                        .clickable {
                                            sharesMap = sharesMap + (m.id to (currentShare - 1).coerceAtLeast(1))
                                        }
                                        .padding(horizontal = 6.dp)
                                )
                                Text("${currentShare}x", color = MintEmerald, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                Text(
                                    "+",
                                    color = MintEmerald,
                                    modifier = Modifier
                                        .clickable {
                                            sharesMap = sharesMap + (m.id to (currentShare + 1).coerceAtMost(10))
                                        }
                                        .padding(horizontal = 6.dp)
                                )
                            }
                        }
                    }
                }

                if (parsedCents > 0L && selectedIds.isNotEmpty()) {
                    val previewEach = parsedCents / selectedIds.size
                    Text(
                        text = if (splitMode == SplitMode.EQUAL)
                            "≈ ${SettlementEngine.formatMoney(previewEach, group.currencySymbol)} / person"
                        else
                            "Weighted across ${selectedIds.size} members",
                        color = MintEmerald,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank() && parsedCents > 0L && selectedIds.isNotEmpty()) {
                        onSave(
                            title,
                            parsedCents,
                            paidById,
                            selectedIds.toList(),
                            splitMode,
                            sharesMap,
                            emptyMap(),
                            category
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MintEmerald, contentColor = Color.Black)
            ) { Text("Save", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextMuted) }
        }
    )
}
