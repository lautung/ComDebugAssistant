package org.example.project

import com.fazecast.jSerialComm.SerialPort
import com.fazecast.jSerialComm.SerialPortDataListener
import com.fazecast.jSerialComm.SerialPortEvent

data class SerialPortInfo(
    val systemName: String,
    val description: String,
)

data class SerialConfig(
    val portName: String,
    val baudRate: Int,
    val dataBits: Int,
    val stopBits: StopBits,
    val parity: Parity,
    val flowControl: FlowControl,
)

enum class StopBits(val label: String, val serialValue: Int) {
    One("1", SerialPort.ONE_STOP_BIT),
    OnePointFive("1.5", SerialPort.ONE_POINT_FIVE_STOP_BITS),
    Two("2", SerialPort.TWO_STOP_BITS),
}

enum class Parity(val label: String, val serialValue: Int) {
    None("无", SerialPort.NO_PARITY),
    Odd("奇校验", SerialPort.ODD_PARITY),
    Even("偶校验", SerialPort.EVEN_PARITY),
    Mark("标记校验", SerialPort.MARK_PARITY),
    Space("空格校验", SerialPort.SPACE_PARITY),
}

enum class FlowControl(val label: String, val serialValue: Int) {
    None("无", SerialPort.FLOW_CONTROL_DISABLED),
    RtsCts("RTS/CTS", SerialPort.FLOW_CONTROL_RTS_ENABLED or SerialPort.FLOW_CONTROL_CTS_ENABLED),
    XonXoff(
        "XON/XOFF",
        SerialPort.FLOW_CONTROL_XONXOFF_IN_ENABLED or SerialPort.FLOW_CONTROL_XONXOFF_OUT_ENABLED,
    ),
}

class SerialPortClient {
    @Volatile
    private var activePort: SerialPort? = null

    val isConnected: Boolean
        get() = activePort?.isOpen == true

    fun listPorts(): List<SerialPortInfo> =
        SerialPort.getCommPorts().map {
            SerialPortInfo(
                systemName = it.systemPortName,
                description = it.descriptivePortName.ifBlank { it.portDescription },
            )
        }

    fun connect(
        config: SerialConfig,
        onBytesReceived: (ByteArray) -> Unit,
        onDisconnected: () -> Unit,
    ): Result<Unit> = runCatching {
        disconnect()

        val port = SerialPort.getCommPort(config.portName)
        port.setComPortParameters(
            config.baudRate,
            config.dataBits,
            config.stopBits.serialValue,
            config.parity.serialValue,
        )
        port.setFlowControl(config.flowControl.serialValue)
        port.setComPortTimeouts(
            SerialPort.TIMEOUT_NONBLOCKING or SerialPort.TIMEOUT_WRITE_BLOCKING,
            0,
            1000,
        )

        if (!port.openPort()) {
            throw IllegalStateException("无法打开串口 ${config.portName}")
        }

        port.addDataListener(object : SerialPortDataListener {
            override fun getListeningEvents(): Int =
                SerialPort.LISTENING_EVENT_DATA_AVAILABLE or SerialPort.LISTENING_EVENT_PORT_DISCONNECTED

            override fun serialEvent(event: SerialPortEvent) {
                when (event.eventType) {
                    SerialPort.LISTENING_EVENT_PORT_DISCONNECTED -> {
                        disconnect()
                        onDisconnected()
                    }

                    SerialPort.LISTENING_EVENT_DATA_AVAILABLE -> {
                        val bytesAvailable = port.bytesAvailable()
                        if (bytesAvailable <= 0) return

                        val buffer = ByteArray(bytesAvailable)
                        val bytesRead = port.readBytes(buffer, buffer.size)
                        if (bytesRead > 0) {
                            onBytesReceived(buffer.copyOf(bytesRead))
                        }
                    }
                }
            }
        })

        activePort = port
    }

    fun send(bytes: ByteArray): Result<Int> = runCatching {
        val port = activePort ?: throw IllegalStateException("串口未连接")
        if (!port.isOpen) {
            throw IllegalStateException("串口未打开")
        }

        val bytesWritten = port.writeBytes(bytes, bytes.size)
        if (bytesWritten < 0) {
            throw IllegalStateException("写入串口失败")
        }
        if (bytesWritten == 0 && bytes.isNotEmpty()) {
            throw IllegalStateException("发送超时，未写入任何字节")
        }
        if (bytesWritten < bytes.size) {
            throw IllegalStateException("写入串口不完整，期望 ${bytes.size} bytes，实际 $bytesWritten bytes")
        }
        bytesWritten
    }

    fun disconnect() {
        activePort?.let {
            it.removeDataListener()
            if (it.isOpen) {
                it.closePort()
            }
        }
        activePort = null
    }
}
