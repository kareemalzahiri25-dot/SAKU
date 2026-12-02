package com.saku.app.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saku.app.data.BudgetCategoryItem
import com.saku.app.data.DataRepository
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.localization.EnglishStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.data.preference.AppLanguage
import com.saku.app.data.preference.AppPreferences
import com.saku.app.ui.common.AdaptiveCenteredItem
import com.saku.app.ui.common.SakuAdaptiveFormScaffold
import com.saku.app.ui.common.adaptiveHorizontalPadding
import com.saku.app.ui.theme.LocalSakuColors
import com.saku.app.ui.theme.SAKUTheme
import com.saku.app.ui.theme.SakuExpenseRed
import com.saku.app.ui.theme.SakuIcons
import kotlinx.coroutines.launch

@Composable
fun BudgetCategoriesScreen(
    onNavigateBack: () -> Unit = {},
    dataRepository: DataRepository? = null,
    appPreferences: AppPreferences? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val resolvedRepository = dataRepository ?: remember(context, isPreview) {
        if (isPreview) DefaultDataRepository() else DefaultDataRepository.getInstance(context)
    }
    val resolvedPreferences = appPreferences ?: remember(context, isPreview) {
        if (isPreview) null else AppPreferences.getInstance(context)
    }

    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val sakuColors = LocalSakuColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val pocketsData by resolvedRepository.pocketsData.collectAsState()
    val categories = if (resolvedPreferences != null) {
        resolvedPreferences.budgetCategories.collectAsState().value
    } else {
        AppPreferences.defaultBudgetCategories(if (isEn) AppLanguage.ENGLISH else AppLanguage.INDONESIAN)
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var addNameText by remember { mutableStateOf("") }
    var addErrorText by remember { mutableStateOf<String?>(null) }

    var editingCategory by remember { mutableStateOf<BudgetCategoryItem?>(null) }
    var editNameText by remember { mutableStateOf("") }
    var editErrorText by remember { mutableStateOf<String?>(null) }

    var deletingCategory by remember { mutableStateOf<BudgetCategoryItem?>(null) }

    val defaultCategories = remember(isEn) {
        AppPreferences.defaultBudgetCategories(if (isEn) AppLanguage.ENGLISH else AppLanguage.INDONESIAN)
    }
    val canRestoreDefaults = categories != defaultCategories

    SakuAdaptiveFormScaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { innerPadding, adaptive ->
        val hPad = adaptiveHorizontalPadding(adaptive)
        val maxContentWidth = 600.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Header
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    ProfileSubPageHeader(
                        title = if (isEn) "Budget Categories" else "Kategori Anggaran",
                        backDescription = strings.back,
                        onBackClick = onNavigateBack
                    )
                }
            }

            // 2. Add Category Action Card
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = sakuColors.cardBg,
                        border = BorderStroke(1.dp, sakuColors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (isEn) {
                                    "Customize budget categories to match your financial planning needs."
                                } else {
                                    "Atur kategori pos anggaran sesuai kebutuhan pengelolaan keuangan Anda."
                                },
                                fontSize = 13.sp,
                                color = sakuColors.textSecondary,
                                lineHeight = 19.sp
                            )

                            Button(
                                onClick = {
                                    addNameText = ""
                                    addErrorText = null
                                    showAddDialog = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("AddBudgetCategoryButton"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = sakuColors.chipActiveBg,
                                    contentColor = sakuColors.chipActiveText
                                )
                            ) {
                                Icon(
                                    painter = painterResource(id = SakuIcons.Add),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isEn) "Add Category" else "Tambah Kategori",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 3. Categories List
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isEn) {
                                    "Categories (${categories.size})"
                                } else {
                                    "Daftar Kategori (${categories.size})"
                                },
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = sakuColors.textSecondary,
                                modifier = Modifier.padding(horizontal = 2.dp)
                            )

                            if (canRestoreDefaults && resolvedPreferences != null) {
                                TextButton(
                                    onClick = {
                                        resolvedPreferences.restoreDefaultBudgetCategories()
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (isEn) "Default categories restored" else "Kategori default dipulihkan"
                                            )
                                        }
                                    }
                                ) {
                                    Text(
                                        text = if (isEn) "Restore Defaults" else "Pulihkan Default",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = sakuColors.title
                                    )
                                }
                            }
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = sakuColors.cardBg,
                            border = BorderStroke(1.dp, sakuColors.cardBorder)
                        ) {
                            if (categories.isEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (isEn) "No categories yet" else "Belum ada kategori anggaran",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = sakuColors.textDark
                                    )
                                    Text(
                                        text = if (isEn) {
                                            "Add a new category above or restore the default categories."
                                        } else {
                                            "Tambahkan kategori baru di atas atau pulihkan kategori default."
                                        },
                                        fontSize = 12.sp,
                                        color = sakuColors.textSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            } else {
                                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                    categories.forEachIndexed { index, category ->
                                        BudgetCategoryRow(
                                            category = category,
                                            isEn = isEn,
                                            onEditClick = {
                                                editingCategory = category
                                                editNameText = category.name
                                                editErrorText = null
                                            },
                                            onDeleteClick = {
                                                deletingCategory = category
                                            }
                                        )
                                        if (index < categories.lastIndex) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp)
                                                    .height(1.dp)
                                                    .background(sakuColors.divider)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showAddDialog) {
        CategoryNameInputDialog(
            title = if (isEn) "Add Category" else "Tambah Kategori",
            value = addNameText,
            placeholder = if (isEn) "e.g. Bills, Education" else "Contoh: Tagihan, Pendidikan",
            errorText = addErrorText,
            confirmLabel = if (isEn) "Add" else "Tambah",
            cancelLabel = strings.cancel,
            onValueChange = {
                addNameText = it
                addErrorText = null
            },
            onConfirm = {
                val trimmed = addNameText.trim()
                when {
                    trimmed.isEmpty() -> {
                        addErrorText = if (isEn) "Category name cannot be empty." else "Nama kategori tidak boleh kosong."
                    }
                    categories.any { it.name.equals(trimmed, ignoreCase = true) } -> {
                        addErrorText = if (isEn) "Category already exists." else "Kategori sudah ada."
                    }
                    else -> {
                        resolvedPreferences?.addBudgetCategory(trimmed)
                        showAddDialog = false
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                if (isEn) "Category added" else "Kategori berhasil ditambahkan"
                            )
                        }
                    }
                }
            },
            onDismiss = { showAddDialog = false }
        )
    }

    editingCategory?.let { target ->
        CategoryNameInputDialog(
            title = if (isEn) "Edit Category" else "Ubah Kategori",
            value = editNameText,
            placeholder = if (isEn) "e.g. Essential, Bills" else "Contoh: Pokok, Tagihan",
            errorText = editErrorText,
            confirmLabel = strings.saveChangesBtn,
            cancelLabel = strings.cancel,
            onValueChange = {
                editNameText = it
                editErrorText = null
            },
            onConfirm = {
                val trimmed = editNameText.trim()
                when {
                    trimmed.isEmpty() -> {
                        editErrorText = if (isEn) "Category name cannot be empty." else "Nama kategori tidak boleh kosong."
                    }
                    categories.any { it.id != target.id && it.name.equals(trimmed, ignoreCase = true) } -> {
                        editErrorText = if (isEn) "Category name already exists." else "Nama kategori sudah digunakan."
                    }
                    else -> {
                        val updated = resolvedPreferences?.updateBudgetCategory(target.id, trimmed) ?: false
                        if (updated) {
                            resolvedRepository.updateBudgetCategoryReferences(target.id, trimmed)
                        }
                        editingCategory = null
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                if (isEn) "Category updated" else "Kategori diperbarui"
                            )
                        }
                    }
                }
            },
            onDismiss = { editingCategory = null }
        )
    }

    deletingCategory?.let { target ->
        val usedCount = pocketsData.pockets.count { it.categoryId == target.id }
        AlertDialog(
            onDismissRequest = { deletingCategory = null },
            containerColor = sakuColors.surface,
            titleContentColor = sakuColors.title,
            textContentColor = sakuColors.textDark,
            title = {
                Text(
                    text = if (isEn) "Delete Category?" else "Hapus Kategori?",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (usedCount > 0) {
                        if (isEn) {
                            "\"${target.name}\" is currently used by $usedCount pocket(s). Removing it will clear the category filter tag on those pockets."
                        } else {
                            "Kategori \"${target.name}\" sedang dipakai oleh $usedCount kantong. Jika dihapus, label kategori pada kantong tersebut akan dikosongkan."
                        }
                    } else {
                        if (isEn) {
                            "Remove \"${target.name}\" from your budget categories?"
                        } else {
                            "Hapus \"${target.name}\" dari daftar kategori anggaran?"
                        }
                    },
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val removed = resolvedPreferences?.removeBudgetCategory(target.id)
                        if (removed != null) {
                            resolvedRepository.clearBudgetCategoryReferences(removed.id)
                        }
                        deletingCategory = null
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                if (isEn) "Category deleted" else "Kategori dihapus"
                            )
                        }
                    }
                ) {
                    Text(
                        text = if (isEn) "Delete" else "Hapus",
                        fontWeight = FontWeight.Bold,
                        color = SakuExpenseRed
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingCategory = null }) {
                    Text(
                        text = strings.cancel,
                        color = sakuColors.textSecondary
                    )
                }
            }
        )
    }
}

@Composable
private fun BudgetCategoryRow(
    category: BudgetCategoryItem,
    isEn: Boolean,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val sakuColors = LocalSakuColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = category.name,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = sakuColors.textDark,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onEditClick,
                modifier = Modifier
                    .size(44.dp)
                    .semantics {
                        contentDescription = if (isEn) "Edit ${category.name}" else "Ubah ${category.name}"
                    }
            ) {
                Icon(
                    painter = painterResource(id = SakuIcons.Edit),
                    contentDescription = null,
                    tint = sakuColors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier
                    .size(44.dp)
                    .semantics {
                        contentDescription = if (isEn) "Delete ${category.name}" else "Hapus ${category.name}"
                    }
            ) {
                Icon(
                    painter = painterResource(id = SakuIcons.Delete),
                    contentDescription = null,
                    tint = SakuExpenseRed,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun CategoryNameInputDialog(
    title: String,
    value: String,
    placeholder: String,
    errorText: String?,
    confirmLabel: String,
    cancelLabel: String,
    onValueChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val sakuColors = LocalSakuColors.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = sakuColors.surface,
        titleContentColor = sakuColors.title,
        textContentColor = sakuColors.textDark,
        title = {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    isError = errorText != null,
                    placeholder = {
                        Text(
                            text = placeholder,
                            fontSize = 13.sp,
                            color = sakuColors.textMuted
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = sakuColors.surfaceVariant,
                        unfocusedContainerColor = sakuColors.surfaceVariant,
                        focusedBorderColor = sakuColors.title,
                        unfocusedBorderColor = sakuColors.border,
                        errorBorderColor = SakuExpenseRed,
                        focusedTextColor = sakuColors.textDark,
                        unfocusedTextColor = sakuColors.textDark
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("BudgetCategoryNameInput")
                )
                if (errorText != null) {
                    Text(
                        text = errorText,
                        fontSize = 11.5.sp,
                        color = SakuExpenseRed
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = confirmLabel,
                    fontWeight = FontWeight.Bold,
                    color = sakuColors.title
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = cancelLabel,
                    color = sakuColors.textSecondary
                )
            }
        }
    )
}

@Preview(name = "Budget Categories Light", device = Devices.PIXEL_7)
@Composable
private fun BudgetCategoriesScreenPreview() {
    SAKUTheme(darkTheme = false) {
        BudgetCategoriesScreen()
    }
}

@Preview(name = "Budget Categories Dark", device = Devices.PIXEL_7)
@Composable
private fun BudgetCategoriesScreenDarkPreview() {
    SAKUTheme(darkTheme = true) {
        BudgetCategoriesScreen()
    }
}
