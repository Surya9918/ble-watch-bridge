package com.example.wearosbridge.ble

import java.util.UUID

object BleConstants {
    // ANCS Service & Characteristic UUIDs
    val ANCS_SERVICE_UUID: UUID = UUID.fromString("7905f431-b5ce-4e99-a40f-4b1e122d00d0")
    val ANCS_NOTIFICATION_SOURCE_UUID: UUID = UUID.fromString("9f300001-1045-43a7-b88b-01030592d027")
    val ANCS_CONTROL_POINT_UUID: UUID = UUID.fromString("69d69a08-7f73-4b6a-9c24-5d285226d130")
    val ANCS_DATA_SOURCE_UUID: UUID = UUID.fromString("22eac6e9-24d6-4bb5-be44-b36ace7c7bfb")

    // Client Characteristic Configuration Descriptor (CCCD)
    val CLIENT_CHARACTERISTIC_CONFIG_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    // Custom iOS Discovery Service UUID (Advertised by iOS Central/Peripheral)
    val CUSTOM_IOS_DISCOVERY_SERVICE_UUID: UUID = UUID.fromString("12345678-1234-1234-1234-1234567890ab")

    // Custom Wear OS Sensor Service & Characteristic UUIDs
    val CUSTOM_SENSOR_SERVICE_UUID: UUID = UUID.fromString("87654321-4321-4321-4321-ba0987654321")
    val HEART_RATE_CHAR_UUID: UUID = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")
    val ACCELEROMETER_CHAR_UUID: UUID = UUID.fromString("11223344-5566-7788-9900-aabbccddeeff")

    // ANCS Command IDs
    const val COMMAND_ID_GET_NOTIFICATION_ATTRIBUTES: Byte = 0x00
    const val COMMAND_ID_GET_APP_ATTRIBUTES: Byte = 0x01
    const val COMMAND_ID_PERFORM_NOTIFICATION_ACTION: Byte = 0x02

    // ANCS Attribute IDs
    const val NOTIFICATION_ATTRIBUTE_APP_IDENTIFIER: Byte = 0x00
    const val NOTIFICATION_ATTRIBUTE_TITLE: Byte = 0x01
    const val NOTIFICATION_ATTRIBUTE_SUBTITLE: Byte = 0x02
    const val NOTIFICATION_ATTRIBUTE_MESSAGE: Byte = 0x03
    const val NOTIFICATION_ATTRIBUTE_MESSAGE_SIZE: Byte = 0x04
    const val NOTIFICATION_ATTRIBUTE_DATE: Byte = 0x05
    const val NOTIFICATION_ATTRIBUTE_POSITIVE_ACTION_LABEL: Byte = 0x06
    const val NOTIFICATION_ATTRIBUTE_NEGATIVE_ACTION_LABEL: Byte = 0x07
}
