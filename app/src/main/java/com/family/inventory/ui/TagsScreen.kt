package com.family.inventory.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.family.inventory.data.SummarySegment

private data class TagRow(val name: String, val segment: SummarySegment?)

/**
 * 标签管理：对齐服务端 v1.0.4 的标签接口。
 * - GET /api/tags 取标签全集（含尚未挂到物品上的独立标签）
 * - GET /api/summary 提供各标签的件数 / 数量
 * - POST /api/tags 新建、DELETE /api/tags/{name} 删除、PUT /api/tags/rename 重命名
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagsScreen(vm: MainViewModel) {
    LaunchedEffect(Unit) {
        vm.refreshTags()
        vm.loadSummary()
    }

    var renaming by remember { mutableStateOf<TagRow?>(null) }
    var newName by remember { mutableStateOf("") }
    var creating by remember { mutableStateOf(false) }
    var createName by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<TagRow?>(null) }

    val counts = remember(vm.summary) {
        vm.summary?.byTag?.associateBy { it.name.lowercase() }.orEmpty()
    }
    val rows = remember(vm.tags, counts) {
        (vm.tags + counts.values.map { it.name })
            .filter { it != MainViewModel.NO_TAG_LABEL && it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
            .map { TagRow(it, counts[it.lowercase()]) }
    }
    val untagged = vm.summary?.byTag?.firstOrNull { it.name == MainViewModel.NO_TAG_LABEL }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("标签管理", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(
                            "重命名一处，所有物品同步更新",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { vm.goToItems() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回物品列表")
                    }
                },
                actions = {
                    TextButton(onClick = {
                        creating = true
                        createName = ""
                    }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("新建", fontSize = 13.sp)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        if (rows.isEmpty() && vm.summaryLoading) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (rows.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("还没有标签", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "点右上角「新建」先建标签，或在编辑物品时直接填写",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
                items(rows, key = { it.name.lowercase() }) { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                row.name,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                row.segment?.let { "${it.count} 件 · 数量 ${it.quantity}" }
                                    ?: "还没有物品使用",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = {
                            renaming = row
                            newName = row.name
                        }) { Text("重命名", fontSize = 13.sp) }
                        IconButton(onClick = { deleting = row }) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "删除标签",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                        modifier = Modifier.padding(start = 14.dp)
                    )
                }

                if (untagged != null) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "未打标签",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "${untagged.count} 件",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    // 新建标签
    if (creating) {
        AlertDialog(
            onDismissRequest = { creating = false },
            title = { Text("新建标签") },
            text = {
                Column {
                    OutlinedTextField(
                        value = createName,
                        onValueChange = { createName = it },
                        singleLine = true,
                        placeholder = { Text("如：季节性、待整理") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "可以先建好标签，之后在新增 / 编辑物品时点选使用。",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val n = createName.trim()
                        creating = false
                        if (n.isNotEmpty()) vm.createTag(n)
                    },
                    enabled = createName.isNotBlank()
                ) { Text("新建") }
            },
            dismissButton = { TextButton(onClick = { creating = false }) { Text("取消") } }
        )
    }

    // 重命名
    val renameTarget = renaming
    if (renameTarget != null) {
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("重命名标签") },
            text = {
                Column {
                    Text("把「${renameTarget.name}」改成：", fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        singleLine = true,
                        placeholder = { Text("新标签名称") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "所有使用该标签的物品都会同步更新；若新名字已存在，会自动合并。",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val n = newName.trim()
                    renaming = null
                    if (n.isNotEmpty()) vm.renameTag(renameTarget.name, n)
                }) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { renaming = null }) { Text("取消") }
            }
        )
    }

    // 删除
    val deleteTarget = deleting
    if (deleteTarget != null) {
        val count = deleteTarget.segment?.count ?: 0
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("删除标签") },
            text = {
                Text(
                    if (count > 0)
                        "删除「${deleteTarget.name}」后，$count 件物品上的该标签会被移除，物品本身保留。"
                    else "删除「${deleteTarget.name}」？该标签当前没有物品使用。",
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    deleting = null
                    vm.deleteTag(deleteTarget.name)
                }) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("取消") } }
        )
    }
}
