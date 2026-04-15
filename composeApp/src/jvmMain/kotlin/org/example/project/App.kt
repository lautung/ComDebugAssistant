package org.example.project

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.swing.SwingUtilities

private val baudRates = listOf(9600, 19200, 38400, 57600, 115200, 230400, 460800, 921600)
private val dataBitsOptions = listOf(5, 6, 7, 8)
private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss.SSS")

private enum class MessageFormat(val label: String) {
    Text("文本"),
    Hex("HEX"),
}

private enum class ConnectionStatus {
    Disconnected,
    Connected,
    Error,
}

@Composable
@Preview
fun App() {
    MaterialTheme {
        val serialClient = remember { SerialPortClient() }
        val logs = remember { mutableStateListOf<LogLine>() }
        var ports by remember { mutableStateOf(serialClient.listPorts()) }
        var selectedPort by remember { mutableStateOf(ports.firstOrNull()) }
        var baudRate by remember { mutableStateOf(115200) }
        var dataBits by remember { mutableStateOf(8) }
        var stopBits by remember { mutableStateOf(StopBits.One) }
        var parity by remember { mutableStateOf(Parity.None) }
        var flowControl by remember { mutableStateOf(FlowControl.None) }
        var textEncoding by remember { mutableStateOf(TextEncodingOption.Utf8) }
        var customEncodingName by remember { mutableStateOf("") }
        var receiveFormat by remember { mutableStateOf(MessageFormat.Text) }
        var sendFormat by remember { mutableStateOf(MessageFormat.Text) }
        var appendCrLf by remember { mutableStateOf(false) }
        var sendText by remember { mutableStateOf("") }
        var statusText by remember { mutableStateOf("未连接") }
        var status by remember { mutableStateOf(ConnectionStatus.Disconnected) }
        var connected by remember { mutableStateOf(false) }

        fun currentCharsetResult() = resolveTextCharset(textEncoding, customEncodingName)

        fun addLog(direction: LogDirection, message: String) {
            val apply = {
                logs += LogLine(LocalTime.now().format(timeFormatter), direction, message)
                if (logs.size > 500) {
                    logs.removeRange(0, logs.size - 500)
                }
            }

            if (SwingUtilities.isEventDispatchThread()) {
                apply()
            } else {
                SwingUtilities.invokeLater(apply)
            }
        }

        fun refreshPorts() {
            ports = serialClient.listPorts()
            selectedPort = selectedPort?.let { selected ->
                ports.firstOrNull { it.systemName == selected.systemName }
            } ?: ports.firstOrNull()
            addLog(LogDirection.System, "已刷新串口列表，共 ${ports.size} 个")
        }

        fun disconnect() {
            serialClient.disconnect()
            connected = false
            status = ConnectionStatus.Disconnected
            statusText = "未连接"
            addLog(LogDirection.System, "已断开连接")
        }

        fun connect() {
            val port = selectedPort
            if (port == null) {
                status = ConnectionStatus.Error
                statusText = "没有可连接的串口"
                addLog(LogDirection.Error, "没有可连接的串口")
                return
            }

            val config = SerialConfig(
                portName = port.systemName,
                baudRate = baudRate,
                dataBits = dataBits,
                stopBits = stopBits,
                parity = parity,
                flowControl = flowControl,
            )

            serialClient.connect(
                config = config,
                onBytesReceived = { bytes ->
                    val message = when (receiveFormat) {
                        MessageFormat.Text -> {
                            currentCharsetResult().fold(
                                onSuccess = { charset -> bytes.toString(charset) },
                                onFailure = {
                                addLog(LogDirection.Error, it.message ?: "文本编码不可用")
                                    bytes.toHexString()
                                },
                            )
                        }

                        MessageFormat.Hex -> bytes.toHexString()
                    }
                    addLog(LogDirection.Rx, message)
                },
                onDisconnected = {
                    connected = false
                    status = ConnectionStatus.Error
                    statusText = "设备已断开"
                    addLog(LogDirection.Error, "串口设备已断开")
                },
            ).onSuccess {
                connected = true
                status = ConnectionStatus.Connected
                statusText = "已连接 ${port.systemName} @ $baudRate"
                addLog(LogDirection.System, "已连接 ${port.systemName}")
            }.onFailure {
                connected = false
                status = ConnectionStatus.Error
                statusText = "连接失败"
                addLog(LogDirection.Error, it.message ?: "连接失败")
            }
        }

        fun send() {
            val bytes = when (sendFormat) {
                MessageFormat.Text -> {
                    val charset = currentCharsetResult().getOrElse {
                        addLog(LogDirection.Error, it.message ?: "文本编码不可用")
                        return
                    }
                    val payload = if (appendCrLf) "$sendText\r\n" else sendText
                    payload.toByteArray(charset)
                }

                MessageFormat.Hex -> {
                    parseHexBytes(sendText).getOrElse {
                        addLog(LogDirection.Error, it.message ?: "HEX 格式错误")
                        return
                    }
                }
            }

            if (bytes.isEmpty()) {
                addLog(LogDirection.Error, "发送内容为空")
                return
            }

            serialClient.send(bytes).onSuccess { count ->
                addLog(
                    LogDirection.Tx,
                    when (sendFormat) {
                        MessageFormat.Text -> sendText
                        MessageFormat.Hex -> bytes.toHexString()
                    } + " ($count bytes)",
                )
            }.onFailure {
                addLog(LogDirection.Error, it.message ?: "发送失败")
            }
        }

        DisposableEffect(Unit) {
            onDispose {
                serialClient.disconnect()
            }
        }

        SerialAppContent(
            ports = ports,
            selectedPort = selectedPort,
            onSelectedPortChange = { selectedPort = it },
            baudRate = baudRate,
            onBaudRateChange = { baudRate = it },
            dataBits = dataBits,
            onDataBitsChange = { dataBits = it },
            stopBits = stopBits,
            onStopBitsChange = { stopBits = it },
            parity = parity,
            onParityChange = { parity = it },
            flowControl = flowControl,
            onFlowControlChange = { flowControl = it },
            textEncoding = textEncoding,
            onTextEncodingChange = { textEncoding = it },
            customEncodingName = customEncodingName,
            onCustomEncodingNameChange = { customEncodingName = it },
            receiveFormat = receiveFormat,
            onReceiveFormatChange = { receiveFormat = it },
            sendFormat = sendFormat,
            onSendFormatChange = { sendFormat = it },
            appendCrLf = appendCrLf,
            onAppendCrLfChange = { appendCrLf = it },
            sendText = sendText,
            onSendTextChange = { sendText = it },
            statusText = statusText,
            status = status,
            connected = connected,
            logs = logs,
            onRefreshPorts = ::refreshPorts,
            onConnect = ::connect,
            onDisconnect = ::disconnect,
            onSend = ::send,
            onClearLogs = { logs.clear() },
            onClipboardCopyFailure = {
                addLog(LogDirection.Error, "无法访问系统剪贴板，请稍后重试")
            },
        )
    }
}

@Composable
private fun SerialAppContent(
    ports: List<SerialPortInfo>,
    selectedPort: SerialPortInfo?,
    onSelectedPortChange: (SerialPortInfo) -> Unit,
    baudRate: Int,
    onBaudRateChange: (Int) -> Unit,
    dataBits: Int,
    onDataBitsChange: (Int) -> Unit,
    stopBits: StopBits,
    onStopBitsChange: (StopBits) -> Unit,
    parity: Parity,
    onParityChange: (Parity) -> Unit,
    flowControl: FlowControl,
    onFlowControlChange: (FlowControl) -> Unit,
    textEncoding: TextEncodingOption,
    onTextEncodingChange: (TextEncodingOption) -> Unit,
    customEncodingName: String,
    onCustomEncodingNameChange: (String) -> Unit,
    receiveFormat: MessageFormat,
    onReceiveFormatChange: (MessageFormat) -> Unit,
    sendFormat: MessageFormat,
    onSendFormatChange: (MessageFormat) -> Unit,
    appendCrLf: Boolean,
    onAppendCrLfChange: (Boolean) -> Unit,
    sendText: String,
    onSendTextChange: (String) -> Unit,
    statusText: String,
    status: ConnectionStatus,
    connected: Boolean,
    logs: List<LogLine>,
    onRefreshPorts: () -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onSend: () -> Unit,
    onClearLogs: () -> Unit,
    onClipboardCopyFailure: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .safeContentPadding()
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Header(statusText, status)

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PortSelectField(
                    value = selectedPort,
                    ports = ports,
                    enabled = !connected,
                    onValueChange = onSelectedPortChange,
                    modifier = Modifier.width(260.dp),
                )
                SelectField("波特率", baudRate, baudRates, Int::toString, !connected, onBaudRateChange)
                SelectField("数据位", dataBits, dataBitsOptions, Int::toString, !connected, onDataBitsChange)
                SelectField("停止位", stopBits, StopBits.entries, { it.label }, !connected, onStopBitsChange)
                SelectField("校验位", parity, Parity.entries, { it.label }, !connected, onParityChange)
                SelectField("流控", flowControl, FlowControl.entries, { it.label }, !connected, onFlowControlChange)
                SelectField("文本编码", textEncoding, TextEncodingOption.entries, { it.label }, true, onTextEncodingChange)
                if (textEncoding == TextEncodingOption.Custom) {
                    val encodingError = resolveTextCharset(textEncoding, customEncodingName).exceptionOrNull()?.message
                    OutlinedTextField(
                        value = customEncodingName,
                        onValueChange = onCustomEncodingNameChange,
                        modifier = Modifier.width(180.dp),
                        label = { Text("自定义编码") },
                        singleLine = true,
                        isError = encodingError != null,
                        supportingText = {
                            if (encodingError != null) {
                                Text(encodingError)
                            }
                        },
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(onClick = onRefreshPorts, enabled = !connected) {
                    Text("刷新串口")
                }
                Button(onClick = onConnect, enabled = !connected && selectedPort != null) {
                    Text("连接")
                }
                OutlinedButton(onClick = onDisconnect, enabled = connected) {
                    Text("断开")
                }
            }

            LogPanel(
                logs = logs,
                receiveFormat = receiveFormat,
                onReceiveFormatChange = onReceiveFormatChange,
                onClearLogs = onClearLogs,
                onClipboardCopyFailure = onClipboardCopyFailure,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )

            SendPanel(
                sendText = sendText,
                onSendTextChange = onSendTextChange,
                sendFormat = sendFormat,
                onSendFormatChange = onSendFormatChange,
                appendCrLf = appendCrLf,
                onAppendCrLfChange = onAppendCrLfChange,
                textEncoding = textEncoding,
                customEncodingName = customEncodingName,
                connected = connected,
                onSend = onSend,
                onFormatHex = {
                    normalizeHexInput(sendText).onSuccess(onSendTextChange)
                },
            )
        }
    }
}

@Composable
private fun Header(statusText: String, status: ConnectionStatus) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column {
            Text(
                text = "串口调试助手",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "连接设备，查看接收数据，发送文本或 HEX 指令",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        StatusPill(statusText, status)
    }
}

@Composable
private fun StatusPill(text: String, status: ConnectionStatus) {
    val color = when (status) {
        ConnectionStatus.Connected -> Color(0xFF0F766E)
        ConnectionStatus.Disconnected -> MaterialTheme.colorScheme.onSurfaceVariant
        ConnectionStatus.Error -> MaterialTheme.colorScheme.error
    }
    Row(
        modifier = Modifier
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, RoundedCornerShape(8.dp)),
        )
        Text(text = text, color = color, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PortSelectField(
    value: SerialPortInfo?,
    ports: List<SerialPortInfo>,
    enabled: Boolean,
    onValueChange: (SerialPortInfo) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("串口", style = MaterialTheme.typography.labelLarge)
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                enabled = enabled && ports.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    value?.let { "${it.systemName} - ${it.description}" } ?: "未发现串口",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                ports.forEach { port ->
                    DropdownMenuItem(
                        text = { Text("${port.systemName} - ${port.description}") },
                        onClick = {
                            onValueChange(port)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun <T> SelectField(
    label: String,
    value: T,
    options: List<T>,
    optionLabel: (T) -> String,
    enabled: Boolean,
    onValueChange: (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.width(132.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(optionLabel(value), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(optionLabel(option)) },
                        onClick = {
                            onValueChange(option)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun LogPanel(
    logs: List<LogLine>,
    receiveFormat: MessageFormat,
    onReceiveFormatChange: (MessageFormat) -> Unit,
    onClearLogs: () -> Unit,
    onClipboardCopyFailure: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val systemClipboard = LocalClipboard.current
    val systemClipboardManager = LocalClipboardManager.current
    val safeClipboard = remember(systemClipboard) {
        SafeClipboard(systemClipboard)
    }
    val safeClipboardManager = remember(systemClipboardManager) {
        SafeClipboardManager(systemClipboardManager)
    }
    val listState = rememberLazyListState()

    fun copyToClipboard(text: String) {
        safeClipboardManager
            .setTextSafely(AnnotatedString(text))
            .onFailure { onClipboardCopyFailure() }
    }

    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) {
            listState.scrollToItem(logs.lastIndex)
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("通信日志", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectField(
                    label = "接收显示",
                    value = receiveFormat,
                    options = MessageFormat.entries,
                    optionLabel = { it.label },
                    enabled = true,
                    onValueChange = onReceiveFormatChange,
                )
                OutlinedButton(
                    onClick = { copyToClipboard(logs.toClipboardText()) },
                    enabled = logs.isNotEmpty(),
                    modifier = Modifier.height(56.dp),
                ) {
                    Text("复制全部")
                }
                TextButton(
                    onClick = onClearLogs,
                    enabled = logs.isNotEmpty(),
                    modifier = Modifier.height(56.dp),
                ) {
                    Text("清空日志")
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                .padding(12.dp),
        ) {
            if (logs.isEmpty()) {
                Text(
                    "暂无数据。连接串口后，接收和发送内容会显示在这里。",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                CompositionLocalProvider(
                    LocalClipboard provides safeClipboard,
                    LocalClipboardManager provides safeClipboardManager,
                ) {
                    SelectionContainer {
                        LazyColumn(
                            state = listState,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(logs) { line ->
                                LogRow(
                                    line = line,
                                    onCopy = { copyToClipboard(line.toClipboardText()) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LogRow(line: LogLine, onCopy: () -> Unit) {
    val directionColor = when (line.direction) {
        LogDirection.Rx -> Color(0xFF2563EB)
        LogDirection.Tx -> Color(0xFF0F766E)
        LogDirection.System -> MaterialTheme.colorScheme.onSurfaceVariant
        LogDirection.Error -> MaterialTheme.colorScheme.error
    }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
            line.toDisplayText(),
            modifier = Modifier.weight(1f),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = directionColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        DisableSelection {
            TextButton(onClick = onCopy, modifier = Modifier.height(32.dp)) {
                Text("复制")
            }
        }
    }
}

@Composable
private fun SendPanel(
    sendText: String,
    onSendTextChange: (String) -> Unit,
    sendFormat: MessageFormat,
    onSendFormatChange: (MessageFormat) -> Unit,
    appendCrLf: Boolean,
    onAppendCrLfChange: (Boolean) -> Unit,
    textEncoding: TextEncodingOption,
    customEncodingName: String,
    connected: Boolean,
    onSend: () -> Unit,
    onFormatHex: () -> Unit,
) {
    val hexValidationError = when {
        sendFormat != MessageFormat.Hex || sendText.isBlank() -> null
        else -> parseHexBytes(sendText).exceptionOrNull()?.message
    }
    val textEncodingError = when {
        sendFormat != MessageFormat.Text -> null
        else -> resolveTextCharset(textEncoding, customEncodingName).exceptionOrNull()?.message
    }
    val canSend = connected && sendText.isNotBlank() && hexValidationError == null && textEncodingError == null

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("发送区", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectField(
                    label = "发送格式",
                    value = sendFormat,
                    options = MessageFormat.entries,
                    optionLabel = { it.label },
                    enabled = true,
                    onValueChange = onSendFormatChange,
                )
                Row(
                    modifier = Modifier.heightIn(min = 56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Switch(
                        checked = appendCrLf,
                        onCheckedChange = onAppendCrLfChange,
                        enabled = sendFormat == MessageFormat.Text,
                    )
                    Text("追加 CRLF")
                }
                if (sendFormat == MessageFormat.Hex) {
                    OutlinedButton(
                        onClick = onFormatHex,
                        enabled = sendText.isNotBlank() && hexValidationError == null,
                        modifier = Modifier.height(56.dp),
                    ) {
                        Text("格式化 HEX")
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(
                    value = sendText,
                    onValueChange = onSendTextChange,
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 5,
                    isError = hexValidationError != null,
                    placeholder = {
                        Text(
                            when (sendFormat) {
                                MessageFormat.Text -> "输入要发送的文本"
                                MessageFormat.Hex -> "例如: 01 03 00 00 00 02 C4 0B"
                            },
                        )
                    },
                )
                if (hexValidationError != null) {
                    Text(hexValidationError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                } else if (textEncodingError != null) {
                    Text(textEncodingError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                } else if (sendFormat == MessageFormat.Hex) {
                    Text("支持空格、逗号、分号或连续 HEX 字符。", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }
            Button(
                onClick = onSend,
                enabled = canSend,
                modifier = Modifier.height(56.dp),
            ) {
                Text("发送")
            }
        }
    }
}
