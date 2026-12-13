package com.typefree.ime.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.typefree.ime.MainActivity
import com.typefree.core.ime.enhancer.ContextTriggerDictManager
import com.typefree.core.ime.enhancer.PhraseBatchCodec
import com.typefree.core.ime.enhancer.StarterPresetCatalog
import com.typefree.core.ime.enhancer.StarterPresetPack
import com.typefree.ime.data.AppRepository
import com.typefree.ime.data.ClipboardBottomSymbols
import com.typefree.ime.data.ClipboardEntry
import com.typefree.ime.data.DefaultPresets
import com.typefree.ime.data.HistoryRetention
import com.typefree.ime.data.SnippetEntry
import com.typefree.ime.data.SnippetMatcher
import com.typefree.ime.i18n.AppLang
import com.typefree.ime.i18n.AppStrings
import com.typefree.ime.i18n.LocalAppLanguage
import com.typefree.ime.i18n.tr
import com.typefree.ime.ime.clipboard.ClipboardSmartExtractor
import com.typefree.ime.ime.clipboard.SmartClipKind
import com.typefree.ime.ime.engine.T9PinyinHelper
import com.typefree.ime.ui.AppDestinations
import com.typefree.ime.ui.components.ContinuousRoundedCornerShape
import com.typefree.ime.ui.components.SmoothDisclosure
import com.typefree.ime.ui.components.SpringSegmentedControl
import com.typefree.ime.ui.components.TypeFreeIcons
import com.typefree.ime.ui.theme.TypeFreeAmber
import com.typefree.ime.ui.theme.TypeFreeEmerald
import com.typefree.ime.ui.theme.TypeFreeRose
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets

private enum class ClipHistoryCategoryFilter {
    ALL,
    CODES,
    LINKS,
    CONTACTS
}

internal object CommonPhrasesUiHelper {
    /**
     * Keep starter preset packs collapsed by default whenever the user already has phrases
     * or has already imported any starter pack, returning first-screen space to user phrases.
     */
    fun shouldExpandStarterPacksByDefault(
        totalPhraseCount: Int,
        appliedPackCount: Int
    ): Boolean = totalPhraseCount == 0 && appliedPackCount == 0

    /**
     * Compact shortcut badge label, e.g. "/tf · 九键 83".
     */
    fun formatShortcutBadge(
        normalizedCode: String,
        t9Digits: String,
        appLang: AppLang
    ): String {
        val code = normalizedCode.trim()
        if (code.isEmpty()) return ""
        val digits = t9Digits.trim().removePrefix("/")
        if (digits.isEmpty()) return code
        return when (appLang) {
            AppLang.EN -> "$code · T9 $digits"
            AppLang.ZH_TW -> "$code · 九鍵 $digits"
            AppLang.ZH_CN -> "$code · 九键 $digits"
        }
    }

    /**
     * Plain text voice trigger chip label (paired with vector [TypeFreeIcons.Mic], never color emoji).
     */
    fun formatVoiceTriggerBadge(triggers: List<String>): String {
        if (triggers.isEmpty()) return ""
        val first = triggers.first().trim()
        if (first.isEmpty()) return ""
        return if (triggers.size > 1) "$first +${triggers.size - 1}" else first
    }
}

object ClipboardAndPhrasesNavigator {
    const val EDIT_ID_NEW = "__new__"

    fun openInHostApp(
        context: Context,
        editPhraseId: String? = null,
        fromBackgroundService: Boolean = false
    ) {
        runCatching {
            val intent = Intent(context, MainActivity::class.java).apply {
                if (fromBackgroundService) {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
                    )
                } else {
                    addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                }
                putExtra(AppDestinations.EXTRA_OPEN_TAB, AppDestinations.TAB_GENERAL)
                putExtra(AppDestinations.EXTRA_OPEN_CLIPBOARD_MANAGER, true)
                if (!editPhraseId.isNullOrBlank()) {
                    putExtra(AppDestinations.EXTRA_EDIT_PHRASE_ID, editPhraseId)
                }
            }
            context.startActivity(intent)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClipboardAndPhrasesScreen(
    repository: AppRepository,
    initialEditPhraseId: String? = null,
    onConsumeEditPhraseId: () -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val appLang = LocalAppLanguage.current
    val settings by repository.settings.collectAsState()
    val clipboardItems by repository.clipboardItems.collectAsState()
    val phrases = remember(settings.snippets) {
        settings.snippets.filterNot { SnippetMatcher.isDesktopOnlySnippetContent(it.content) }
    }
    val starterPacks = remember { StarterPresetCatalog.allPacks(includeDesktopOnly = false) }

    var activeSubTab by rememberSaveable { mutableIntStateOf(0) } // 0: 常用语, 1: 剪贴板历史, 2: 规则与清理
    var phraseQuery by rememberSaveable { mutableStateOf("") }
    var clipQuery by rememberSaveable { mutableStateOf("") }
    var clipCategory by rememberSaveable { mutableStateOf(ClipHistoryCategoryFilter.ALL) }

    var showPhraseEditor by remember { mutableStateOf(false) }
    var editingPhrase by remember { mutableStateOf<SnippetEntry?>(null) }
    var showBatchImportDialog by remember { mutableStateOf(false) }
    var batchImportDraft by rememberSaveable { mutableStateOf("") }
    var showExportDialog by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val out = ByteArrayOutputStream()
                        val buf = ByteArray(8192)
                        var total = 0
                        while (total < MAX_BATCH_IMPORT_FILE_BYTES) {
                            val n = stream.read(buf, 0, minOf(buf.size, MAX_BATCH_IMPORT_FILE_BYTES - total))
                            if (n <= 0) break
                            out.write(buf, 0, n)
                            total += n
                        }
                        ContextTriggerDictManager.decodeTextAutoCharset(out.toByteArray())
                    } ?: error("无法读取所选文件")
                }
            }
            loaded.fold(
                onSuccess = { text ->
                    batchImportDraft = text
                    val parsed = PhraseBatchCodec.parseBatchText(text)
                    Toast.makeText(
                        context,
                        AppStrings.pick(
                            appLang,
                            "已读取文件，识别到 ${parsed.items.size} 条常用语",
                            "Loaded file: ${parsed.items.size} phrase(s) detected",
                            "已讀取檔案，識別到 ${parsed.items.size} 條常用語"
                        ),
                        Toast.LENGTH_SHORT
                    ).show()
                },
                onFailure = { err ->
                    Toast.makeText(
                        context,
                        AppStrings.pick(
                            appLang,
                            "读取文件失败：${err.message ?: "请检查文件格式"}",
                            "Failed to read file: ${err.message ?: "invalid file"}",
                            "讀取檔案失敗：${err.message ?: "請檢查檔案格式"}"
                        ),
                        Toast.LENGTH_LONG
                    ).show()
                }
            )
        }
    }

    val exportFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val exportPayload = SnippetMatcher.exportBatchPhrases(phrases)
        val exportCount = phrases.size
        coroutineScope.launch {
            val writeResult = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(exportPayload.toByteArray(StandardCharsets.UTF_8))
                        out.flush()
                    } ?: error("无法写入目标文件")
                }
            }
            writeResult.fold(
                onSuccess = {
                    Toast.makeText(
                        context,
                        AppStrings.pick(
                            appLang,
                            "✓ 已导出 $exportCount 条常用语到文件",
                            "✓ Exported $exportCount phrase(s) to file",
                            "✓ 已匯出 $exportCount 條常用語至檔案"
                        ),
                        Toast.LENGTH_SHORT
                    ).show()
                },
                onFailure = { err ->
                    Toast.makeText(
                        context,
                        AppStrings.pick(
                            appLang,
                            "导出失败：${err.message ?: "无法写入文件"}",
                            "Export failed: ${err.message ?: "write error"}",
                            "匯出失敗：${err.message ?: "無法寫入檔案"}"
                        ),
                        Toast.LENGTH_LONG
                    ).show()
                }
            )
        }
    }

    var batchSelectMode by remember { mutableStateOf(false) }
    var selectedClipIds by remember { mutableStateOf(setOf<String>()) }

    LaunchedEffect(initialEditPhraseId) {
        val target = initialEditPhraseId?.trim().orEmpty()
        if (target.isNotEmpty()) {
            activeSubTab = 0
            editingPhrase = if (target == ClipboardAndPhrasesNavigator.EDIT_ID_NEW) {
                null
            } else {
                phrases.firstOrNull { it.id == target }
            }
            showPhraseEditor = true
            onConsumeEditPhraseId()
        }
    }

    val savedPhraseSet = remember(phrases) {
        phrases.map { it.content.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    val filteredPhrases = remember(phrases, phraseQuery) {
        val q = phraseQuery.trim()
        if (q.isEmpty()) {
            phrases
        } else {
            phrases.filter { p ->
                p.content.contains(q, ignoreCase = true) ||
                    p.title.contains(q, ignoreCase = true) ||
                    p.flypyCode.contains(q, ignoreCase = true) ||
                    p.voiceTriggers.contains(q, ignoreCase = true)
            }
        }
    }

    val filteredClips = remember(clipboardItems, clipQuery, clipCategory, appLang) {
        val q = clipQuery.trim()
        clipboardItems.filter { item ->
            val matchesQuery = q.isEmpty() || item.text.contains(q, ignoreCase = true)
            if (!matchesQuery) return@filter false
            when (clipCategory) {
                ClipHistoryCategoryFilter.ALL -> true
                ClipHistoryCategoryFilter.CODES -> {
                    val ex = ClipboardSmartExtractor.extractAll(item.text, appLang)
                    ex.any {
                        it.kind == SmartClipKind.OTP_CODE ||
                            it.kind == SmartClipKind.PICKUP_CODE ||
                            it.kind == SmartClipKind.TRACKING_NUMBER
                    }
                }
                ClipHistoryCategoryFilter.LINKS -> {
                    ClipboardSmartExtractor.extractAll(item.text, appLang)
                        .any { it.kind == SmartClipKind.URL }
                }
                ClipHistoryCategoryFilter.CONTACTS -> {
                    val ex = ClipboardSmartExtractor.extractAll(item.text, appLang)
                    ex.any {
                        it.kind == SmartClipKind.PHONE ||
                            it.kind == SmartClipKind.EMAIL ||
                            it.kind == SmartClipKind.ADDRESS
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Header Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = tr("返回", "Back", "返回")
                            )
                        }
                        Text(
                            text = tr("剪贴板与常用语", "Clipboard & Common Phrases", "剪貼簿與常用語"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (activeSubTab == 0) {
                        Button(
                            onClick = {
                                editingPhrase = null
                                showPhraseEditor = true
                            },
                            modifier = Modifier.height(36.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            shape = ContinuousRoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TypeFreeEmerald)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = tr("新建常用语", "New Phrase", "新增常用語"),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    } else if (activeSubTab == 1 && clipboardItems.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                batchSelectMode = !batchSelectMode
                                selectedClipIds = emptySet()
                            }
                        ) {
                            Text(
                                text = if (batchSelectMode) tr("完成", "Done", "完成") else tr("批量管理", "Select", "批次管理"),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // 3-Segment Tab Bar
                val tabs = listOf(
                    tr("常用语 (${phrases.size})", "Phrases (${phrases.size})", "常用語 (${phrases.size})"),
                    tr("历史 (${clipboardItems.size})", "History (${clipboardItems.size})", "歷史 (${clipboardItems.size})"),
                    tr("规则与清理", "Rules", "規則與清理")
                )
                SpringSegmentedControl(
                    options = tabs,
                    selectedIndex = activeSubTab,
                    onSelect = { idx ->
                        activeSubTab = idx
                        if (idx != 1) {
                            batchSelectMode = false
                            selectedClipIds = emptySet()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )
            }
        }

        when (activeSubTab) {
            0 -> CommonPhrasesSubPage(
                phrases = filteredPhrases,
                allPhrases = settings.snippets,
                starterPacks = starterPacks,
                totalCount = phrases.size,
                canReorder = phraseQuery.isBlank() && phrases.size > 1,
                searchQuery = phraseQuery,
                onSearchChange = { phraseQuery = it },
                onCreateNew = {
                    editingPhrase = null
                    showPhraseEditor = true
                },
                onOpenBatchImport = {
                    showBatchImportDialog = true
                },
                onOpenExport = {
                    if (phrases.isEmpty()) {
                        Toast.makeText(
                            context,
                            AppStrings.pick(appLang, "暂无可导出的常用语", "No phrases to export", "暫無可匯出的常用語"),
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        showExportDialog = true
                    }
                },
                onImportStarterPack = { pack ->
                    var addedCount = 0
                    repository.updateSettings { curr ->
                        val (merged, added) = SnippetMatcher.importStarterPresetPack(curr.snippets, pack)
                        addedCount = added
                        if (added > 0) curr.copy(snippets = merged) else curr
                    }
                    val packName = if (appLang == AppLang.EN) pack.titleEn else pack.titleZh
                    val msg = if (addedCount > 0) {
                        AppStrings.pick(
                            appLang,
                            "已导入「$packName」新增 $addedCount 条常用语",
                            "Imported $addedCount phrase(s) from \"$packName\"",
                            "已匯入「$packName」新增 $addedCount 條常用語"
                        )
                    } else {
                        AppStrings.pick(
                            appLang,
                            "「$packName」中的常用语均已存在，未覆盖已有编码",
                            "All phrases in \"$packName\" already exist (existing codes kept)",
                            "「$packName」中的常用語均已存在，未覆蓋已有編碼"
                        )
                    }
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                },
                onLoadPresets = {
                    val existingContents = phrases.map { it.content.trim() }.toSet()
                    val defaults = DefaultPresets.defaultSnippets()
                        .filter { it.content.trim() !in existingContents }
                        .map { it.copy(enabled = true) }
                    if (defaults.isNotEmpty()) {
                        repository.updateSettings { curr -> curr.copy(snippets = curr.snippets + defaults) }
                    }
                    Toast.makeText(
                        context,
                        AppStrings.pick(appLang, "已载入示例常用语", "Sample phrases loaded", "已載入範例常用語"),
                        Toast.LENGTH_SHORT
                    ).show()
                },
                onToggleEnabled = { id, enabled ->
                    repository.updateSettings { curr ->
                        curr.copy(snippets = curr.snippets.map { if (it.id == id) it.copy(enabled = enabled) else it })
                    }
                },
                onMove = { id, delta -> repository.moveCommonPhrase(id, delta) },
                onEdit = { entry ->
                    editingPhrase = entry
                    showPhraseEditor = true
                },
                onDelete = { entry ->
                    repository.deleteCommonPhrase(entry.id)
                    Toast.makeText(
                        context,
                        AppStrings.pick(appLang, "已删除常用语", "Deleted phrase", "已刪除常用語"),
                        Toast.LENGTH_SHORT
                    ).show()
                },
                onCopy = { text ->
                    copyTextToSystemClipboard(context, text)
                    Toast.makeText(
                        context,
                        AppStrings.pick(appLang, "已复制到剪贴板", "Copied to clipboard", "已複製到剪貼簿"),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            )

            1 -> ClipboardHistorySubPage(
                items = filteredClips,
                totalCount = clipboardItems.size,
                savedPhraseSet = savedPhraseSet,
                searchQuery = clipQuery,
                onSearchChange = { clipQuery = it },
                category = clipCategory,
                onCategoryChange = { clipCategory = it },
                batchSelectMode = batchSelectMode,
                selectedIds = selectedClipIds,
                onToggleSelectId = { id ->
                    selectedClipIds = if (id in selectedClipIds) selectedClipIds - id else selectedClipIds + id
                },
                onSelectAllVisible = {
                    selectedClipIds = if (selectedClipIds.size == filteredClips.size) {
                        emptySet()
                    } else {
                        filteredClips.map { it.id }.toSet()
                    }
                },
                onDeleteSelected = {
                    val count = selectedClipIds.size
                    if (count > 0) {
                        repository.deleteClipboardItems(selectedClipIds)
                        selectedClipIds = emptySet()
                        batchSelectMode = false
                        Toast.makeText(
                            context,
                            AppStrings.pick(appLang, "已删除 $count 条记录", "Deleted $count items", "已刪除 $count 筆紀錄"),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                onClearAllHistory = {
                    repository.clearUnpinnedClipboardItems()
                    val remaining = repository.clipboardItems.value.map { it.id }.toSet()
                    if (remaining.isNotEmpty()) {
                        repository.deleteClipboardItems(remaining)
                    }
                    Toast.makeText(
                        context,
                        AppStrings.pick(appLang, "已清空临时剪贴板历史（常用语不受影响）", "Cleared clipboard history", "已清空臨時剪貼簿歷史"),
                        Toast.LENGTH_SHORT
                    ).show()
                },
                onToggleSaveAsPhrase = { text ->
                    val added = repository.toggleCommonPhraseFromClipboard(text)
                    Toast.makeText(
                        context,
                        if (added) {
                            AppStrings.pick(appLang, "✓ 已存入常用语", "✓ Saved to Common Phrases", "✓ 已存入常用語")
                        } else {
                            AppStrings.pick(appLang, "已从常用语移除", "Removed from Common Phrases", "已從常用語移除")
                        },
                        Toast.LENGTH_SHORT
                    ).show()
                },
                onCopy = { text ->
                    copyTextToSystemClipboard(context, text)
                    Toast.makeText(
                        context,
                        AppStrings.pick(appLang, "已复制", "Copied", "已複製"),
                        Toast.LENGTH_SHORT
                    ).show()
                },
                onDeleteSingle = { id ->
                    repository.deleteClipboardItem(id)
                }
            )

            else -> ClipboardRulesSubPage(repository = repository)
        }
    }

    if (showPhraseEditor) {
        SharedSnippetEditorDialog(
            initialSnippet = editingPhrase,
            onDismiss = { showPhraseEditor = false },
            onSave = { saved ->
                repository.upsertCommonPhrase(saved)
                showPhraseEditor = false
                Toast.makeText(
                    context,
                    if (editingPhrase == null) {
                        AppStrings.pick(appLang, "✓ 已保存常用语", "✓ Phrase saved", "✓ 已儲存常用語")
                    } else {
                        AppStrings.pick(appLang, "✓ 已更新常用语", "✓ Phrase updated", "✓ 已更新常用語")
                    },
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    if (showBatchImportDialog) {
        BatchImportPhrasesDialog(
            draftText = batchImportDraft,
            onDraftChange = { batchImportDraft = it },
            onPickFile = {
                importFileLauncher.launch(
                    arrayOf("text/plain", "text/tab-separated-values", "text/*", "application/octet-stream")
                )
            },
            onPasteClipboard = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                val clip = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                if (clip.isBlank()) {
                    Toast.makeText(
                        context,
                        AppStrings.pick(appLang, "剪贴板为空", "Clipboard is empty", "剪貼簿為空"),
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    batchImportDraft = clip
                }
            },
            onDismiss = { showBatchImportDialog = false },
            onConfirmImport = { raw ->
                var importRes = SnippetMatcher.batchImportPhrases(emptyList(), "")
                repository.updateSettings { curr ->
                    importRes = SnippetMatcher.batchImportPhrases(curr.snippets, raw)
                    if (importRes.addedCount > 0) curr.copy(snippets = importRes.snippets) else curr
                }
                showBatchImportDialog = false
                batchImportDraft = ""
                val msg = if (importRes.addedCount > 0) {
                    if (importRes.skippedCount > 0) {
                        AppStrings.pick(
                            appLang,
                            "✓ 已批量导入 ${importRes.addedCount} 条常用语，跳过 ${importRes.skippedCount} 条重复或无效项",
                            "✓ Imported ${importRes.addedCount} phrase(s), skipped ${importRes.skippedCount}",
                            "✓ 已批次匯入 ${importRes.addedCount} 條常用語，略過 ${importRes.skippedCount} 條重複或無效項"
                        )
                    } else {
                        AppStrings.pick(
                            appLang,
                            "✓ 已批量导入 ${importRes.addedCount} 条常用语",
                            "✓ Imported ${importRes.addedCount} phrase(s)",
                            "✓ 已批次匯入 ${importRes.addedCount} 條常用語"
                        )
                    }
                } else {
                    AppStrings.pick(
                        appLang,
                        "未新增常用语（已跳过 ${importRes.skippedCount} 条重复或无效项，原有短码未覆盖）",
                        "No new phrases added (skipped ${importRes.skippedCount}; existing codes kept)",
                        "未新增常用語（已略過 ${importRes.skippedCount} 條重複或無效項，原有短碼未覆蓋）"
                    )
                }
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        )
    }

    if (showExportDialog) {
        ExportPhrasesDialog(
            phraseCount = phrases.size,
            onDismiss = { showExportDialog = false },
            onCopyAll = {
                val exported = SnippetMatcher.exportBatchPhrases(phrases)
                copyTextToSystemClipboard(context, exported)
                showExportDialog = false
                Toast.makeText(
                    context,
                    AppStrings.pick(
                        appLang,
                        "✓ 已复制 ${phrases.size} 条常用语到剪贴板",
                        "✓ Copied ${phrases.size} phrase(s) to clipboard",
                        "✓ 已複製 ${phrases.size} 條常用語至剪貼簿"
                    ),
                    Toast.LENGTH_SHORT
                ).show()
            },
            onSaveToFile = {
                showExportDialog = false
                exportFileLauncher.launch("typefree-phrases.txt")
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CommonPhrasesSubPage(
    phrases: List<SnippetEntry>,
    allPhrases: List<SnippetEntry>,
    starterPacks: List<StarterPresetPack>,
    totalCount: Int,
    canReorder: Boolean,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onCreateNew: () -> Unit,
    onOpenBatchImport: () -> Unit,
    onOpenExport: () -> Unit,
    onImportStarterPack: (StarterPresetPack) -> Unit,
    onLoadPresets: () -> Unit,
    onToggleEnabled: (String, Boolean) -> Unit,
    onMove: (String, Int) -> Unit,
    onEdit: (SnippetEntry) -> Unit,
    onDelete: (SnippetEntry) -> Unit,
    onCopy: (String) -> Unit
) {
    val appLang = LocalAppLanguage.current
    val appliedStarterPackCount = remember(allPhrases, starterPacks) {
        starterPacks.count { SnippetMatcher.isStarterPackApplied(allPhrases, it) }
    }
    var starterPacksExpanded by rememberSaveable {
        mutableStateOf(
            CommonPhrasesUiHelper.shouldExpandStarterPacksByDefault(
                totalPhraseCount = totalCount,
                appliedPackCount = appliedStarterPackCount
            )
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "phrases_search_and_tools") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Single-line compact search bar placed right below the 3-segment switcher
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp),
                    shape = ContinuousRoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (searchQuery.isNotEmpty()) {
                            TypeFreeEmerald.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.36f)
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = TypeFreeIcons.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = tr(
                                        "搜索常用语、备注或 /编码…",
                                        "Search phrases, labels, or /code…",
                                        "搜尋常用語、備註或 /編碼…"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onSearchChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(TypeFreeEmerald),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .clickable { onSearchChange("") },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = tr("清除", "Clear", "清除"),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                // Compact secondary pill: Import
                Surface(
                    onClick = onOpenBatchImport,
                    modifier = Modifier.height(38.dp),
                    shape = ContinuousRoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.36f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = TypeFreeIcons.TrayImport,
                            contentDescription = tr("批量导入", "Batch Import", "批次匯入"),
                            tint = TypeFreeEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = tr("导入", "Import", "匯入"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Compact secondary pill: Export
                val exportEnabled = totalCount > 0
                Surface(
                    onClick = onOpenExport,
                    enabled = exportEnabled,
                    modifier = Modifier.height(38.dp),
                    shape = ContinuousRoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = if (exportEnabled) 0.36f else 0.2f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = TypeFreeIcons.TrayExport,
                            contentDescription = tr("导出", "Export", "匯出"),
                            tint = if (exportEnabled) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            },
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = tr("导出", "Export", "匯出"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (exportEnabled) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                            },
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        if (starterPacks.isNotEmpty() && searchQuery.isBlank()) {
            item(key = "phrases_starter_packs") {
                StarterPresetPacksStrip(
                    packs = starterPacks,
                    existingPhrases = allPhrases,
                    appliedCount = appliedStarterPackCount,
                    expanded = starterPacksExpanded,
                    onToggleExpanded = { starterPacksExpanded = !starterPacksExpanded },
                    appLang = appLang,
                    onImportPack = onImportStarterPack
                )
            }
        }

        if (phrases.isEmpty()) {
            item(key = "phrases_empty") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = ContinuousRoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.36f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (searchQuery.isBlank()) {
                                tr("暂无常用语", "No Common Phrases Yet", "暫無常用語")
                            } else {
                                tr("未找到匹配「$searchQuery」的常用语", "No phrases matching \"$searchQuery\"", "找不到符合「$searchQuery」的常用語")
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (searchQuery.isBlank()) {
                            Text(
                                text = tr(
                                    "可将常用邮箱、收货地址、发票抬头或高频回复保存在这里，支持面板点选、/快捷码与语音口令。",
                                    "Save your email, shipping address, billing info, or frequent replies for 1-tap paste, /codes, or voice triggers.",
                                    "可將常用信箱、收件地址、發票抬頭或高頻回覆儲存在這裡，支援面板點選、/快捷碼與語音口令。"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                lineHeight = 19.sp
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onCreateNew,
                                    shape = ContinuousRoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = TypeFreeEmerald)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(tr("新建常用语", "New Phrase", "新增常用語"), fontWeight = FontWeight.SemiBold)
                                }
                                OutlinedButton(
                                    onClick = onLoadPresets,
                                    shape = ContinuousRoundedCornerShape(10.dp)
                                ) {
                                    Text(tr("载入示例", "Load Samples", "載入範例"))
                                }
                            }
                        }
                    }
                }
            }
        } else {
            itemsIndexed(phrases, key = { _, item -> "phrase_${item.id}" }) { idx, phrase ->
                CommonPhraseEntryCard(
                    phrase = phrase,
                    canMoveUp = canReorder && idx > 0,
                    canMoveDown = canReorder && idx < phrases.lastIndex,
                    appLang = appLang,
                    onToggleEnabled = { enabled -> onToggleEnabled(phrase.id, enabled) },
                    onMoveUp = { onMove(phrase.id, -1) },
                    onMoveDown = { onMove(phrase.id, 1) },
                    onCopy = { onCopy(phrase.content) },
                    onEdit = { onEdit(phrase) },
                    onDelete = { onDelete(phrase) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CommonPhraseEntryCard(
    phrase: SnippetEntry,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    appLang: AppLang,
    onToggleEnabled: (Boolean) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val normCode = remember(phrase.flypyCode) { SnippetMatcher.normalizeFlypyCode(phrase.flypyCode) }
    val t9Digits = remember(normCode) {
        if (normCode.startsWith("/") && normCode.length > 1) {
            T9PinyinHelper.syllableToDigits(normCode.removePrefix("/"))
        } else {
            ""
        }
    }
    val shortcutBadge = remember(normCode, t9Digits, appLang) {
        CommonPhrasesUiHelper.formatShortcutBadge(normCode, t9Digits, appLang)
    }
    val triggers = remember(phrase.voiceTriggers) { SnippetMatcher.parseTriggerList(phrase.voiceTriggers) }
    val voiceBadge = remember(triggers) { CommonPhrasesUiHelper.formatVoiceTriggerBadge(triggers) }
    val hasDistinctTitle = phrase.title.isNotBlank() && phrase.title.trim() != phrase.content.trim()
    val showTapOnlyBadge = shortcutBadge.isEmpty() && voiceBadge.isEmpty() && !hasDistinctTitle
    var overflowMenuExpanded by remember { mutableStateOf(false) }

    Surface(
        onClick = onEdit,
        modifier = Modifier.fillMaxWidth(),
        shape = ContinuousRoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (phrase.enabled) {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.34f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header: title + compact metadata badges on the left, compact Switch on the right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (hasDistinctTitle) {
                        Text(
                            text = phrase.title.trim(),
                            style = MaterialTheme.typography.titleSmall,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (phrase.enabled) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (shortcutBadge.isNotEmpty() || voiceBadge.isNotEmpty() || showTapOnlyBadge) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (shortcutBadge.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = TypeFreeEmerald.copy(alpha = if (phrase.enabled) 0.12f else 0.06f)
                                ) {
                                    Text(
                                        text = shortcutBadge,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (phrase.enabled) {
                                            TypeFreeEmerald
                                        } else {
                                            TypeFreeEmerald.copy(alpha = 0.55f)
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                                    )
                                }
                            }
                            if (voiceBadge.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(
                                        alpha = if (phrase.enabled) 0.75f else 0.42f
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = TypeFreeIcons.Mic,
                                            contentDescription = null,
                                            tint = if (phrase.enabled) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                            },
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = voiceBadge,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (phrase.enabled) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (showTapOnlyBadge) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = TypeFreeAmber.copy(alpha = 0.12f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = TypeFreeIcons.Pin,
                                            contentDescription = null,
                                            tint = TypeFreeAmber,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = tr("面板点选", "Tap-to-Paste", "面板點選"),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TypeFreeAmber
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier.height(28.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Switch(
                        checked = phrase.enabled,
                        onCheckedChange = onToggleEnabled,
                        modifier = Modifier.scale(0.82f),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = TypeFreeEmerald,
                            checkedBorderColor = TypeFreeEmerald
                        )
                    )
                }
            }

            // Body preview: calm 2-line preview with comfortable line height
            Text(
                text = phrase.content,
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                color = if (phrase.enabled) {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.58f)
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))

            // Clean lightweight footer: Copy + Edit + Overflow menu (Move Up / Move Down / Delete)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (!phrase.enabled) {
                    Text(
                        text = tr("已停用", "Disabled", "已停用"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                    )
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onCopy)
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = TypeFreeIcons.Copy,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = tr("复制", "Copy", "複製"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onEdit)
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = tr("编辑", "Edit", "編輯"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Box {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { overflowMenuExpanded = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = TypeFreeIcons.MoreHoriz,
                                contentDescription = tr("更多操作", "More actions", "更多操作"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = overflowMenuExpanded,
                            onDismissRequest = { overflowMenuExpanded = false }
                        ) {
                            if (canMoveUp || canMoveDown) {
                                DropdownMenuItem(
                                    text = { Text(tr("上移", "Move Up", "上移"), fontSize = 13.sp) },
                                    enabled = canMoveUp,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowUp,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        overflowMenuExpanded = false
                                        onMoveUp()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(tr("下移", "Move Down", "下移"), fontSize = 13.sp) },
                                    enabled = canMoveDown,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        overflowMenuExpanded = false
                                        onMoveDown()
                                    }
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = tr("删除", "Delete", "刪除"),
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = TypeFreeIcons.Trash,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                onClick = {
                                    overflowMenuExpanded = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StarterPresetPacksStrip(
    packs: List<StarterPresetPack>,
    existingPhrases: List<SnippetEntry>,
    appliedCount: Int,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    appLang: AppLang,
    onImportPack: (StarterPresetPack) -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "starterPacksChevronRotation"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ContinuousRoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.34f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Compact collapsible banner header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpanded)
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(TypeFreeEmerald.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = TypeFreeIcons.PackageBox,
                        contentDescription = null,
                        tint = TypeFreeEmerald,
                        modifier = Modifier.size(15.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = tr("开箱常用语预置包", "Starter Phrase Packs", "開箱常用語預置包"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = tr("一键补充模板 · 不覆盖已有编码", "One-tap templates · Keeps existing codes", "一鍵補充範本 · 不覆蓋已有編碼"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (appliedCount > 0) {
                    Surface(
                        shape = CircleShape,
                        color = TypeFreeEmerald.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = tr("已导入 $appliedCount/${packs.size}", "$appliedCount/${packs.size} added", "已匯入 $appliedCount/${packs.size}"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TypeFreeEmerald,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
                        )
                    }
                }

                Icon(
                    imageVector = TypeFreeIcons.ChevronDown,
                    contentDescription = if (expanded) {
                        tr("收起预置包", "Collapse packs", "收起預置包")
                    } else {
                        tr("展开预置包", "Expand packs", "展開預置包")
                    },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(16.dp)
                        .rotate(chevronRotation)
                )
            }

            SmoothDisclosure(expanded = expanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
                    )
                    // Full-bleed LazyRow with horizontal contentPadding avoids hard clipping at inner box padding
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(packs, key = { it.id }) { pack ->
                            val alreadyApplied = remember(existingPhrases, pack) {
                                SnippetMatcher.isStarterPackApplied(existingPhrases, pack)
                            }
                            Surface(
                                modifier = Modifier.width(236.dp),
                                shape = ContinuousRoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f),
                                border = BorderStroke(
                                    1.dp,
                                    if (alreadyApplied) {
                                        TypeFreeEmerald.copy(alpha = 0.42f)
                                    } else {
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)
                                    }
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (appLang == AppLang.EN) pack.titleEn else pack.titleZh,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = tr("${pack.phrases.size} 条", "${pack.phrases.size} items", "${pack.phrases.size} 條"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(start = 6.dp)
                                        )
                                    }
                                    Text(
                                        text = if (appLang == AppLang.EN) pack.subtitleEn else pack.subtitleZh,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        minLines = 2,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        lineHeight = 16.sp
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        pack.previewCodes.forEach { code ->
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                                border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                                            ) {
                                                Text(
                                                    text = code,
                                                    fontSize = 11.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(30.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        if (alreadyApplied) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = TypeFreeEmerald,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = tr("已导入", "Imported", "已匯入"),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = TypeFreeEmerald
                                                )
                                            }
                                        } else {
                                            Button(
                                                onClick = { onImportPack(pack) },
                                                modifier = Modifier.height(30.dp),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = TypeFreeEmerald)
                                            ) {
                                                Text(
                                                    text = tr("一键导入", "Import", "一鍵匯入"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClipboardHistorySubPage(
    items: List<ClipboardEntry>,
    totalCount: Int,
    savedPhraseSet: Set<String>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    category: ClipHistoryCategoryFilter,
    onCategoryChange: (ClipHistoryCategoryFilter) -> Unit,
    batchSelectMode: Boolean,
    selectedIds: Set<String>,
    onToggleSelectId: (String) -> Unit,
    onSelectAllVisible: () -> Unit,
    onDeleteSelected: () -> Unit,
    onClearAllHistory: () -> Unit,
    onToggleSaveAsPhrase: (String) -> Unit,
    onCopy: (String) -> Unit,
    onDeleteSingle: (String) -> Unit
) {
    val appLang = LocalAppLanguage.current
    val nowMs = remember(items) { System.currentTimeMillis() }
    var confirmClearAll by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        if (batchSelectMode && items.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onSelectAllVisible) {
                        Text(
                            if (selectedIds.size == items.size) tr("取消全选", "Deselect All", "取消全選")
                            else tr("全选当前 (${items.size})", "Select All (${items.size})", "全選目前 (${items.size})")
                        )
                    }
                    Button(
                        enabled = selectedIds.isNotEmpty(),
                        onClick = onDeleteSelected,
                        colors = ButtonDefaults.buttonColors(containerColor = TypeFreeRose),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(tr("删除已选 (${selectedIds.size})", "Delete (${selectedIds.size})", "刪除已選 (${selectedIds.size})"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "clip_search_and_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (totalCount > 0 || searchQuery.isNotBlank()) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            placeholder = {
                                Text(tr("搜索全部复制记录…", "Search clipboard history…", "搜尋全部複製紀錄…"), fontSize = 13.sp)
                            },
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            trailingIcon = if (searchQuery.isNotEmpty()) {
                                {
                                    IconButton(onClick = { onSearchChange("") }) {
                                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                }
                            } else null
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val filters = listOf(
                            ClipHistoryCategoryFilter.ALL to tr("全部", "All", "全部"),
                            ClipHistoryCategoryFilter.CODES to tr("验证码/单号", "Codes", "驗證碼/單號"),
                            ClipHistoryCategoryFilter.LINKS to tr("链接", "Links", "連結"),
                            ClipHistoryCategoryFilter.CONTACTS to tr("号码/邮箱/地址", "Contacts", "號碼/信箱/地址")
                        )
                        filters.forEach { (cat, label) ->
                            val sel = category == cat
                            FilterChip(
                                selected = sel,
                                onClick = { onCategoryChange(cat) },
                                label = { Text(label, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TypeFreeEmerald,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }

                        if (totalCount > 0) {
                            Spacer(modifier = Modifier.width(4.dp))
                            TextButton(
                                onClick = {
                                    if (confirmClearAll) {
                                        confirmClearAll = false
                                        onClearAllHistory()
                                    } else {
                                        confirmClearAll = true
                                    }
                                }
                            ) {
                                Text(
                                    text = if (confirmClearAll) tr("再点一次确认清空", "Tap again to confirm", "再點一次確認清空")
                                    else tr("清空历史 ($totalCount)", "Clear ($totalCount)", "清空歷史 ($totalCount)"),
                                    color = TypeFreeRose,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            if (items.isEmpty()) {
                item(key = "clip_history_empty") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (totalCount == 0) tr("暂无剪贴板历史记录", "No Clipboard History", "暫無剪貼簿歷史紀錄")
                                else tr("没有符合筛选条件的记录", "No Matching Clips", "沒有符合篩選條件的紀錄"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tr(
                                    "日常复制的文本会自动暂存在本机（自动跳过密码管理器敏感内容），点「存常用」可永久收入常用语库。",
                                    "Copied text is stored locally (skipping password manager items). Tap \"Save Phrase\" to keep items permanently.",
                                    "日常複製的文字會自動暫存在本機（自動跳過密碼管理器敏感內容），點「存常用」可永久收入常用語庫。"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(items, key = { "clip_${it.id}" }) { entry ->
                    val isSaved = entry.text.trim() in savedPhraseSet
                    val extractions = remember(entry.text, appLang) {
                        ClipboardSmartExtractor.extractAll(entry.text, appLang)
                    }
                    val relTime = remember(entry.timestamp, nowMs, appLang) {
                        ClipboardSmartExtractor.formatRelativeTime(entry.timestamp, nowMs, appLang)
                    }
                    val isChecked = entry.id in selectedIds

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (batchSelectMode) onToggleSelectId(entry.id) else onCopy(entry.text)
                            },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            1.dp,
                            if (isSaved) TypeFreeAmber.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.42f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (batchSelectMode) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { onToggleSelectId(entry.id) }
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = relTime,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (!batchSelectMode) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            TextButton(
                                                onClick = { onToggleSaveAsPhrase(entry.text) },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Icon(
                                                    imageVector = TypeFreeIcons.Pin,
                                                    contentDescription = null,
                                                    tint = if (isSaved) TypeFreeAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(
                                                    text = if (isSaved) tr("已存常用", "Saved", "已存常用")
                                                    else tr("存常用", "Save Phrase", "存常用"),
                                                    fontSize = 12.sp,
                                                    color = if (isSaved) TypeFreeAmber else MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            TextButton(
                                                onClick = { onCopy(entry.text) },
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(tr("复制", "Copy", "複製"), fontSize = 12.sp)
                                            }
                                            IconButton(
                                                onClick = { onDeleteSingle(entry.id) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = tr("删除", "Delete", "刪除"),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = entry.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )

                                if (extractions.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        extractions.forEach { ex ->
                                            Surface(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { onCopy(ex.extractedValue) },
                                                shape = RoundedCornerShape(8.dp),
                                                color = TypeFreeEmerald.copy(alpha = 0.12f),
                                                border = BorderStroke(0.8.dp, TypeFreeEmerald.copy(alpha = 0.4f))
                                            ) {
                                                Text(
                                                    text = ex.chipLabel,
                                                    fontSize = 11.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = TypeFreeEmerald,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClipboardRulesSubPage(
    repository: AppRepository
) {
    val appLang = LocalAppLanguage.current
    val settings by repository.settings.collectAsState()
    val resolvedBottomSyms = remember(settings.clipboardBottomSymbols) {
        settings.resolvedClipboardBottomSymbols()
    }
    var bottomSymsDraft by remember(resolvedBottomSyms) {
        mutableStateOf(ClipboardBottomSymbols.toEditableText(resolvedBottomSyms))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "rules_switches") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PreferenceSwitchRow(
                        title = tr("自动记录剪贴板历史", "Save Clipboard History", "自動記錄剪貼簿歷史"),
                        subtitle = tr(
                            "自动收纳最近 200 条复制文本，自动过滤密码框与密码管理器敏感内容",
                            "Store up to 200 recent clips locally while skipping password fields & password managers",
                            "自動收納最近 200 筆複製文字，自動過濾密碼框與密碼管理器敏感內容"
                        ),
                        checked = settings.clipboardEnabled,
                        onCheckedChange = { enabled ->
                            repository.updateSettings { it.copy(clipboardEnabled = enabled) }
                        }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = tr("临时剪贴板保留期限", "Clipboard History Retention", "臨時剪貼簿保留期限"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = tr(
                                "仅自动清理未存入「常用语」的临时复制记录，常用语永久保留",
                                "Only expires temporary copied items; Common Phrases are kept permanently",
                                "僅自動清理未存入「常用語」的臨時複製紀錄，常用語永久保留"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HistoryRetention.entries.forEach { option ->
                                val selected = settings.clipboardRetention == option
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        repository.updateSettings { it.copy(clipboardRetention = option) }
                                    },
                                    label = {
                                        Text(
                                            text = AppStrings.historyRetentionLabel(option, appLang),
                                            fontSize = 12.sp
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = TypeFreeEmerald,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    PreferenceSwitchRow(
                        title = tr("顶栏刚复制内容一键粘贴提示", "Top-Bar Smart Paste Chip", "頂欄剛複製內容一鍵貼上提示"),
                        subtitle = tr(
                            "复制短信验证码、取件码、链接或文本后在键盘顶栏浮现快捷胶囊",
                            "Surface newly copied OTP codes, pickup codes, links, or text in the keyboard top bar",
                            "複製驗證碼、取件碼、連結或文字後在鍵盤頂欄浮現快捷膠囊"
                        ),
                        checked = settings.clipboardQuickPasteSuggestion,
                        onCheckedChange = { enabled ->
                            repository.updateSettings { it.copy(clipboardQuickPasteSuggestion = enabled) }
                        }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    PreferenceSwitchRow(
                        title = tr("在键盘「全部」列表中隐藏已存常用语", "Hide Saved Phrases in 'All' Tab", "在鍵盤「全部」清單中隱藏已存常用語"),
                        subtitle = tr(
                            "开启后已收入「常用」标签的文本不再重复出现在键盘「全部」历史里",
                            "Avoid showing items already in Common Phrases inside the temporary All list",
                            "開啟後已收入「常用」分頁的文字不再重複出現在鍵盤「全部」歷史裡"
                        ),
                        checked = settings.clipboardHidePinnedInAll,
                        onCheckedChange = { hide ->
                            repository.updateSettings { it.copy(clipboardHidePinnedInAll = hide) }
                        }
                    )
                }
            }
        }

        item(key = "rules_bottom_symbols") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = tr("剪贴板底部快捷符号", "Clipboard Bottom Quick Symbols", "剪貼簿底部快捷符號"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        TextButton(
                            onClick = {
                                bottomSymsDraft = ClipboardBottomSymbols.toEditableText(ClipboardBottomSymbols.DEFAULT_SYMBOLS)
                                repository.updateSettings { it.copy(clipboardBottomSymbols = null) }
                            }
                        ) {
                            Text(tr("恢复默认", "Reset", "恢復預設"), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Text(
                        text = tr(
                            "以空格分隔多个符号（输入 \\n 代表换行），剪贴板底栏支持左右滑动与长按滑选",
                            "Separate symbols with spaces (use \\n for newline); supports horizontal scroll & hold-slide",
                            "以空格分隔多個符號（輸入 \\n 代表換行），剪貼簿底欄支援滑動與長按滑選"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = bottomSymsDraft,
                            onValueChange = { bottomSymsDraft = it },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            textStyle = MaterialTheme.typography.bodySmall
                        )
                        OutlinedButton(
                            onClick = {
                                val parsed = ClipboardBottomSymbols.fromEditableText(bottomSymsDraft)
                                val stored = if (parsed == ClipboardBottomSymbols.DEFAULT_SYMBOLS) null else parsed
                                bottomSymsDraft = ClipboardBottomSymbols.toEditableText(parsed)
                                repository.updateSettings { it.copy(clipboardBottomSymbols = stored) }
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(tr("保存", "Save", "儲存"))
                        }
                    }
                }
            }
        }
    }
}

private const val MAX_BATCH_IMPORT_FILE_BYTES = 2 * 1024 * 1024

@Composable
private fun BatchImportPhrasesDialog(
    draftText: String,
    onDraftChange: (String) -> Unit,
    onPickFile: () -> Unit,
    onPasteClipboard: () -> Unit,
    onDismiss: () -> Unit,
    onConfirmImport: (String) -> Unit
) {
    val parsedPreview = remember(draftText) {
        if (draftText.isBlank()) null else PhraseBatchCodec.parseBatchText(draftText)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = tr("批量导入常用语", "Batch Import Common Phrases", "批次匯入常用語"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.30f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = tr("自动识别常见短语格式（不覆盖已有短码）：", "Auto-detects common formats (keeps existing codes):", "自動識別常見短語格式（不覆蓋已有短碼）："),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "• 搜狗 / 微信短语：yx,1=name@example.com",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• Rime / 制表符：短语\\t编码  或  /编码\\t标题\\t内容",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = tr("• 纯文本：每行一条常用语", "• Plain text: one phrase per line", "• 純文字：每行一條常用語"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = draftText,
                    onValueChange = onDraftChange,
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 5,
                    maxLines = 9,
                    shape = RoundedCornerShape(10.dp),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    placeholder = {
                        Text(
                            text = tr(
                                "在此粘贴多行短语文本，或点击下方按钮选择 .txt / .tsv 文件…",
                                "Paste multi-line phrases here, or pick a .txt / .tsv file below…",
                                "在此貼上多行短語文字，或點選下方按鈕選擇 .txt / .tsv 檔案…"
                            ),
                            fontSize = 12.sp
                        )
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPickFile,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = tr("选择 .txt/.tsv 文件", "Pick .txt/.tsv File", "選擇 .txt/.tsv 檔案"),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(
                        onClick = onPasteClipboard,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(tr("粘贴剪贴板", "Paste", "貼上剪貼簿"), fontSize = 12.sp)
                    }
                }

                if (parsedPreview != null) {
                    Text(
                        text = tr(
                            "预览：可识别 ${parsedPreview.items.size} 条常用语" +
                                if (parsedPreview.skippedLines > 0) "（跳过 ${parsedPreview.skippedLines} 行）" else "",
                            "Preview: ${parsedPreview.items.size} phrase(s) recognized" +
                                if (parsedPreview.skippedLines > 0) " (${parsedPreview.skippedLines} skipped)" else "",
                            "預覽：可識別 ${parsedPreview.items.size} 條常用語" +
                                if (parsedPreview.skippedLines > 0) "（略過 ${parsedPreview.skippedLines} 行）" else ""
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (parsedPreview.items.isNotEmpty()) TypeFreeEmerald else TypeFreeAmber
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = draftText.isNotBlank(),
                onClick = { onConfirmImport(draftText) },
                colors = ButtonDefaults.buttonColors(containerColor = TypeFreeEmerald),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(tr("开始导入", "Import", "開始匯入"), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("取消", "Cancel", "取消"))
            }
        }
    )
}

@Composable
private fun ExportPhrasesDialog(
    phraseCount: Int,
    onDismiss: () -> Unit,
    onCopyAll: () -> Unit,
    onSaveToFile: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = tr("导出全部常用语", "Export Common Phrases", "匯出全部常用語"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = tr(
                        "当前共 $phraseCount 条常用语。导出内容采用 TypeFree 标准制表符格式（/快捷码、标题、正文与语音口令），支持在手机或电脑端无损重新导入。",
                        "Exporting $phraseCount phrase(s) in lossless TypeFree TSV format (/code, title, content, voice triggers) ready for re-import on any device.",
                        "目前共 $phraseCount 條常用語。匯出內容採用 TypeFree 標準定位字元格式，支援在手機或電腦端無損重新匯入。"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )
                Button(
                    onClick = onCopyAll,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TypeFreeEmerald)
                ) {
                    Text(tr("一键复制到剪贴板", "Copy All to Clipboard", "一鍵複製至剪貼簿"), fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onSaveToFile,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(tr("导出为 typefree-phrases.txt 文件", "Save as typefree-phrases.txt", "匯出為 typefree-phrases.txt 檔案"))
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("关闭", "Close", "關閉"))
            }
        }
    )
}

private fun copyTextToSystemClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    runCatching {
        cm.setPrimaryClip(ClipData.newPlainText("TypeFree", text))
    }
}
