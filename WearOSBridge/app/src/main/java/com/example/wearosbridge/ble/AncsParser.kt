package com.example.wearosbridge.ble

import com.example.wearosbridge.data.model.AncsNotification
import com.example.wearosbridge.data.model.CategoryId
import com.example.wearosbridge.data.model.EventFlags
import com.example.wearosbridge.data.model.EventId
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

object AncsParser {

    /**
     * Parses 8-byte Notification Source packet from ANCS.
     * Byte 0: EventID (0=Added, 1=Modified, 2=Removed)
     * Byte 1: EventFlags
     * Byte 2: CategoryID
     * Byte 3: CategoryCount
     * Bytes 4-7: NotificationUID (32-bit uint, Little Endian)
     */
    fun parseNotificationSource(data: ByteArray): AncsNotification? {
        if (data.size < 8) return null

        val eventIdInt = data[0].toInt() and 0xFF
        val eventId = when (eventIdInt) {
            0 -> EventId.ADDED
            1 -> EventId.MODIFIED
            2 -> EventId.REMOVED
            else -> EventId.ADDED
        }

        val flagsByte = data[1].toInt() and 0xFF
        val flags = EventFlags(
            silent = (flagsByte and 0x01) != 0,
            important = (flagsByte and 0x02) != 0,
            preExisting = (flagsByte and 0x04) != 0,
            positiveAction = (flagsByte and 0x08) != 0,
            negativeAction = (flagsByte and 0x10) != 0
        )

        val categoryIdInt = data[2].toInt() and 0xFF
        val categoryId = when (categoryIdInt) {
            0 -> CategoryId.OTHER
            1 -> CategoryId.INCOMING_CALL
            2 -> CategoryId.MISSED_CALL
            3 -> CategoryId.VOICEMAIL
            4 -> CategoryId.SOCIAL
            5 -> CategoryId.SCHEDULE
            6 -> CategoryId.EMAIL
            7 -> CategoryId.NEWS
            8 -> CategoryId.HEALTH_AND_FITNESS
            9 -> CategoryId.LOCATION
            10 -> CategoryId.ENTERTAINMENT
            else -> CategoryId.UNKNOWN
        }

        val categoryCount = data[3].toInt() and 0xFF

        val uidBuffer = ByteBuffer.wrap(data, 4, 4).order(ByteOrder.LITTLE_ENDIAN)
        val uid = uidBuffer.int

        return AncsNotification(
            uid = uid,
            eventId = eventId,
            eventFlags = flags,
            categoryId = categoryId,
            categoryCount = categoryCount
        )
    }

    /**
     * Constructs a CommandIDGetNotificationAttributes packet for Control Point.
     * Format:
     * - CommandID (0x00)
     * - NotificationUID (4 bytes LE)
     * - AttributeID (1 byte) + max length (2 bytes LE if needed)
     */
    fun buildGetNotificationAttributesRequest(notificationUid: Int): ByteArray {
        val stream = ByteArrayOutputStream()
        stream.write(BleConstants.COMMAND_ID_GET_NOTIFICATION_ATTRIBUTES.toInt())

        // UID in Little Endian
        val uidBytes = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(notificationUid).array()
        stream.write(uidBytes)

        // Request AppIdentifier
        stream.write(BleConstants.NOTIFICATION_ATTRIBUTE_APP_IDENTIFIER.toInt())

        // Request Title (max 64 bytes)
        stream.write(BleConstants.NOTIFICATION_ATTRIBUTE_TITLE.toInt())
        val titleLenBytes = ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN).putShort(64.toShort()).array()
        stream.write(titleLenBytes)

        // Request Subtitle (max 64 bytes)
        stream.write(BleConstants.NOTIFICATION_ATTRIBUTE_SUBTITLE.toInt())
        val subLenBytes = ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN).putShort(64.toShort()).array()
        stream.write(subLenBytes)

        // Request Message (max 256 bytes)
        stream.write(BleConstants.NOTIFICATION_ATTRIBUTE_MESSAGE.toInt())
        val msgLenBytes = ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN).putShort(256.toShort()).array()
        stream.write(msgLenBytes)

        return stream.toByteArray()
    }

    /**
     * Parses TLV stream returned on Data Source characteristic.
     * CommandID (1 byte) + NotificationUID (4 bytes LE) + TLV tuple series:
     * AttributeID (1 byte) + AttributeLength (2 bytes LE) + AttributeValue (String)
     */
    fun parseDataSourceAttributes(data: ByteArray, targetNotification: AncsNotification): Boolean {
        if (data.size < 5) return false

        val commandId = data[0].toInt() and 0xFF
        if (commandId != BleConstants.COMMAND_ID_GET_NOTIFICATION_ATTRIBUTES.toInt()) return false

        val uidBuffer = ByteBuffer.wrap(data, 1, 4).order(ByteOrder.LITTLE_ENDIAN)
        val uid = uidBuffer.int
        if (uid != targetNotification.uid) return false

        var index = 5
        val totalLen = data.size

        while (index + 3 <= totalLen) {
            val attributeId = data[index].toInt() and 0xFF
            index += 1

            val lenBuffer = ByteBuffer.wrap(data, index, 2).order(ByteOrder.LITTLE_ENDIAN)
            val attrLen = lenBuffer.short.toInt() and 0xFFFF
            index += 2

            if (index + attrLen > totalLen) break

            val attrBytes = data.copyOfRange(index, index + attrLen)
            val attrValue = String(attrBytes, Charsets.UTF_8)
            index += attrLen

            when (attributeId.toByte()) {
                BleConstants.NOTIFICATION_ATTRIBUTE_APP_IDENTIFIER -> targetNotification.appIdentifier = attrValue
                BleConstants.NOTIFICATION_ATTRIBUTE_TITLE -> targetNotification.title = attrValue
                BleConstants.NOTIFICATION_ATTRIBUTE_SUBTITLE -> targetNotification.subtitle = attrValue
                BleConstants.NOTIFICATION_ATTRIBUTE_MESSAGE -> targetNotification.message = attrValue
            }
        }

        return true
    }
}
